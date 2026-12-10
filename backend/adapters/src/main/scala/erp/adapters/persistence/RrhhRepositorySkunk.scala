package erp.adapters.persistence

import cats.effect.IO
import cats.syntax.all.*
import erp.application.{Page, RrhhRepository}
import erp.domain.*
import erp.domain.rrhh.*
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{OffsetDateTime, ZoneOffset}
import java.util.UUID

final class RrhhRepositorySkunk(db: DbPool) extends RrhhRepository[IO]:

  private final case class EmpleadoNominaRow(
      id: UUID,
      nombre: String,
      departamento: String,
      salario: BigDecimal
  )

  private val estadoCodec: Codec[EstadoNomina] =
    text.eimap(
      s => EstadoNomina.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Estado inválido: $s")
    )(_.toString.toUpperCase)

  private val nominaCodec: Codec[Nomina] =
    (uuid *: text *: timestamptz *: numeric *: estadoCodec).imap {
      case (id, periodo, fecha, total, estado) =>
        Nomina(NominaId(id), periodo, fecha.toInstant, total, estado, Nil)
    } { n =>
      (
        n.id.value,
        n.periodo,
        OffsetDateTime.ofInstant(n.fecha, ZoneOffset.UTC),
        n.total,
        n.estado
      )
    }

  private val detalleCodec: Codec[DetalleNomina] =
    (
      uuid *: uuid *: text *: text *: numeric *: numeric *: numeric *: numeric
    ).imap {
      case (id, empleadoId, nombre, departamento, salarioBase, percepciones, deducciones, neto) =>
        DetalleNomina(
          id = id,
          empleadoId = EmpleadoId(empleadoId),
          nombre = nombre,
          departamento = departamento,
          salarioBase = salarioBase,
          percepciones = percepciones,
          deducciones = deducciones,
          neto = neto
        )
    } { d =>
      (
        d.id,
        d.empleadoId.value,
        d.nombre,
        d.departamento,
        d.salarioBase,
        d.percepciones,
        d.deducciones,
        d.neto
      )
    }

  private val empleadoNominaCodec: Codec[EmpleadoNominaRow] =
    (uuid *: text *: text *: numeric).imap {
      case (id, nombre, departamento, salario) =>
        EmpleadoNominaRow(id, nombre, departamento, salario)
    } { e =>
      (e.id, e.nombre, e.departamento, e.salario)
    }

  private val costoCodec: Codec[CostoDepartamento] =
    (text *: int8 *: numeric).imap {
      case (departamento, empleados, total) => CostoDepartamento(departamento, empleados, total)
    } { c =>
      (c.departamento, c.empleados, c.total)
    }

  private val insertNomina: Query[(String, BigDecimal), Nomina] =
    sql"""
      insert into public.nominas (periodo, total)
      values ($text, $numeric)
      returning id, periodo, fecha, total::numeric, estado
    """.query(nominaCodec)

  private val selectNomina: Query[UUID, Nomina] =
    sql"""
      select id, periodo, fecha, total::numeric, estado
      from public.nominas where id = $uuid
    """.query(nominaCodec)

  private val selectNominasPage: Query[(Int, Int), Nomina] =
    sql"""
      select id, periodo, fecha, total::numeric, estado
      from public.nominas order by periodo desc limit $int4 offset $int4
    """.query(nominaCodec)

  private val countNominas: Query[Void, Long] =
    sql"select count(*) from public.nominas".query(int8)

  private val selectDetalles: Query[UUID, DetalleNomina] =
    sql"""
      select d.id, d.empleado_id, e.nombre, e.departamento,
             d.salario_base::numeric, d.percepciones::numeric,
             d.deducciones::numeric, d.neto::numeric
      from public.detalles_nomina d
      join public.empleados e on e.id = d.empleado_id
      where d.nomina_id = $uuid
      order by e.nombre
    """.query(detalleCodec)

  private val insertDetalleId
      : Query[(UUID, UUID, BigDecimal, BigDecimal, BigDecimal, BigDecimal), UUID] =
    sql"""
      insert into public.detalles_nomina
        (nomina_id, empleado_id, salario_base, percepciones, deducciones, neto)
      values ($uuid, $uuid, $numeric, $numeric, $numeric, $numeric)
      returning id
    """.query(uuid)

  private val selectPeriodo: Query[String, UUID] =
    sql"select id from public.nominas where periodo = $text".query(uuid)

  private val selectActivos: Query[Void, EmpleadoNominaRow] =
    sql"""
      select id, nombre, departamento, salario::numeric
      from public.empleados where activo order by nombre
    """.query(empleadoNominaCodec)

  private val selectCosto: Query[Void, CostoDepartamento] =
    sql"""
      select departamento, count(*)::int8, coalesce(sum(salario), 0)::numeric
      from public.empleados
      where activo
      group by departamento
      order by 3 desc
    """.query(costoCodec)

  def listNominas(page: Int, size: Int): IO[Page[Nomina]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      for
        items <- s.execute(selectNominasPage)((safeSize, safePage * safeSize))
        total <- s.unique(countNominas)
      yield Page(items, safePage, safeSize, total)
    }

  def findNomina(id: NominaId): IO[Option[Nomina]] =
    db.use { s =>
      for
        nomina <- s.option(selectNomina)(id.value)
        detalles <- nomina.fold(IO.pure(List.empty[DetalleNomina]))(_ => s.execute(selectDetalles)(id.value))
      yield nomina.map(_.copy(detalles = detalles))
    }

  def generarNomina(periodo: String): IO[Either[DomainError, Nomina]] =
    db.transaction { s =>
      s.option(selectPeriodo)(periodo).flatMap {
        case Some(_) =>
          IO.pure(Left(DomainError.Conflict(s"Ya existe una nómina para el periodo $periodo")))
        case None =>
          s.execute(selectActivos).flatMap { empleados =>
            if empleados.isEmpty then
              IO.pure(Left(DomainError.Business("No hay empleados activos para generar la nómina")))
            else
              val total = Rrhh.neto(empleados.map(_.salario).sum, BigDecimal(0))
              for
                nomina <- s.unique(insertNomina)((periodo, total))
                detalles <- empleados.traverse { e =>
                  val neto = Rrhh.neto(e.salario, BigDecimal(0))
                  s.unique(insertDetalleId)(
                    (nomina.id.value, e.id, e.salario, e.salario, BigDecimal(0), neto)
                  ).map { detalleId =>
                    DetalleNomina(
                      id = detalleId,
                      empleadoId = EmpleadoId(e.id),
                      nombre = e.nombre,
                      departamento = e.departamento,
                      salarioBase = e.salario,
                      percepciones = e.salario,
                      deducciones = BigDecimal(0),
                      neto = neto
                    )
                  }
                }
                _ <- AsientoWriter.registrar(
                  s,
                  "NOMINA",
                  s"NOMINA-$periodo",
                  s"Nómina $periodo",
                  List(
                    AsientoWriter.Linea("5102", total, BigDecimal(0), Some("Gastos de personal")),
                    AsientoWriter.Linea("2103", BigDecimal(0), total, Some("Sueldos por pagar"))
                  )
                )
              yield Right(nomina.copy(detalles = detalles))
          }
      }
    }

  def costoPorDepartamento: IO[List[CostoDepartamento]] =
    db.use(s => s.execute(selectCosto))
