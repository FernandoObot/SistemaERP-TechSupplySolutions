package erp.adapters.persistence

import cats.effect.IO
import cats.syntax.all.*
import erp.application.{ContabilidadRepository, Page}
import erp.domain.*
import erp.domain.contabilidad.*
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{Instant, OffsetDateTime, ZoneOffset}
import java.util.UUID

final class ContabilidadRepositorySkunk(db: DbPool) extends ContabilidadRepository[IO]:

  private def atUtc(instant: Instant): OffsetDateTime =
    OffsetDateTime.ofInstant(instant, ZoneOffset.UTC)

  private val origenCodec: Codec[OrigenAsiento] =
    text.eimap(
      s => OrigenAsiento.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Origen inválido: $s")
    )(_.toString.toUpperCase)

  private val estadoCodec: Codec[EstadoAsiento] =
    text.eimap(
      s => EstadoAsiento.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Estado inválido: $s")
    )(_.toString.toUpperCase)

  private val tipoCodec: Codec[TipoCuenta] =
    text.eimap(
      s => TipoCuenta.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Tipo inválido: $s")
    )(_.toString.toUpperCase)

  private val asientoCodec: Codec[Asiento] =
    (
      uuid *: text *: timestamptz *: text *: text.opt *: origenCodec *: estadoCodec
    ).imap {
      case (id, numero, fecha, descripcion, referencia, origen, estado) =>
        Asiento(
          id = AsientoId(id),
          numero = numero,
          fecha = fecha.toInstant,
          descripcion = descripcion,
          referencia = referencia,
          origen = origen,
          estado = estado,
          lineas = Nil
        )
    } { a =>
      (
        a.id.value,
        a.numero,
        atUtc(a.fecha),
        a.descripcion,
        a.referencia,
        a.origen,
        a.estado
      )
    }

  private val lineaCodec: Codec[LineaAsiento] =
    (
      uuid *: uuid *: text *: text *: numeric *: numeric *: text.opt
    ).imap {
      case (id, cuentaId, codigo, nombre, debe, haber, descripcion) =>
        LineaAsiento(
          id = id,
          cuentaId = CuentaContableId(cuentaId),
          codigo = codigo,
          nombre = nombre,
          debe = debe,
          haber = haber,
          descripcion = descripcion
        )
    } { l =>
      (
        l.id,
        l.cuentaId.value,
        l.codigo,
        l.nombre,
        l.debe,
        l.haber,
        l.descripcion
      )
    }

  private val balanceCodec: Codec[BalanceRow] =
    (text *: text *: tipoCodec *: numeric *: numeric).imap {
      case (codigo, nombre, tipo, debe, haber) => BalanceRow(codigo, nombre, tipo, debe, haber)
    } { b =>
      (b.codigo, b.nombre, b.tipo, b.debe, b.haber)
    }

  private val selectAsientosPage: Query[(Int, Int), Asiento] =
    sql"""
      select id, numero, fecha, descripcion, referencia, origen, estado
      from public.asientos order by fecha desc, numero desc limit $int4 offset $int4
    """.query(asientoCodec)

  private val countAsientos: Query[Void, Long] =
    sql"select count(*) from public.asientos".query(int8)

  private val selectAsiento: Query[UUID, Asiento] =
    sql"""
      select id, numero, fecha, descripcion, referencia, origen, estado
      from public.asientos where id = $uuid
    """.query(asientoCodec)

  private val selectLineas: Query[UUID, LineaAsiento] =
    sql"""
      select l.id, l.cuenta_id, c.codigo, c.nombre,
             l.debe::numeric, l.haber::numeric, l.descripcion
      from public.lineas_asiento l
      join public.plan_cuentas c on c.id = l.cuenta_id
      where l.asiento_id = $uuid
      order by l.id
    """.query(lineaCodec)

  private val insertAsiento: Query[(String, Option[String], String), Asiento] =
    sql"""
      insert into public.asientos (descripcion, referencia, origen)
      values ($text, ${text.opt}, $text)
      returning id, numero, fecha, descripcion, referencia, origen, estado
    """.query(asientoCodec)

  private val insertLinea: Command[(UUID, UUID, BigDecimal, BigDecimal, Option[String])] =
    sql"""
      insert into public.lineas_asiento (asiento_id, cuenta_id, debe, haber, descripcion)
      values ($uuid, $uuid, $numeric, $numeric, ${text.opt})
    """.command

  private val selectCuentaActiva: Query[UUID, UUID] =
    sql"select id from public.plan_cuentas where id = $uuid and activa".query(uuid)

  private val selectBalance: Query[(OffsetDateTime, OffsetDateTime, OffsetDateTime, OffsetDateTime), BalanceRow] =
    sql"""
      select c.codigo, c.nombre, c.tipo,
             coalesce(sum(case when a.estado = 'REGISTRADO'
                                and a.fecha >= $timestamptz
                                and a.fecha <  $timestamptz
                               then l.debe else 0 end), 0)::numeric,
             coalesce(sum(case when a.estado = 'REGISTRADO'
                                and a.fecha >= $timestamptz
                                and a.fecha <  $timestamptz
                               then l.haber else 0 end), 0)::numeric
      from public.plan_cuentas c
      left join public.lineas_asiento l on l.cuenta_id = c.id
      left join public.asientos a on a.id = l.asiento_id
      group by c.codigo, c.nombre, c.tipo
      order by c.codigo
    """.query(balanceCodec)

  def listAsientos(page: Int, size: Int): IO[Page[Asiento]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      for
        items <- s.execute(selectAsientosPage)((safeSize, safePage * safeSize))
        total <- s.unique(countAsientos)
      yield Page(items, safePage, safeSize, total)
    }

  def findAsiento(id: AsientoId): IO[Option[Asiento]] =
    db.use { s =>
      for
        asiento <- s.option(selectAsiento)(id.value)
        lineas <- asiento.fold(IO.pure(List.empty[LineaAsiento]))(_ => s.execute(selectLineas)(id.value))
      yield asiento.map(_.copy(lineas = lineas))
    }

  def crearAsiento(input: AsientoInput): IO[Either[DomainError, Asiento]] =
    db.transaction { s =>
      input.lineas
        .traverse(l => s.option(selectCuentaActiva)(l.cuentaId.value).map(id => (l, id)))
        .flatMap { resueltas =>
          val faltantes = resueltas.collect { case (l, None) => l.cuentaId.value.toString }
          if faltantes.nonEmpty then
            IO.pure(
              Left(DomainError.Business(s"Cuentas contables inexistentes o inactivas: ${faltantes.mkString(", ")}"))
            )
          else
            for
              asiento <- s.unique(insertAsiento)(
                (input.descripcion, input.referencia, input.origen.toString.toUpperCase)
              )
              _ <- input.lineas.traverse { l =>
                s.execute(insertLinea)((asiento.id.value, l.cuentaId.value, l.debe, l.haber, l.descripcion))
              }
              lineas <- s.execute(selectLineas)(asiento.id.value)
            yield Right(asiento.copy(lineas = lineas))
        }
    }

  def balancePrueba(desde: Instant, hasta: Instant): IO[List[BalanceRow]] =
    db.use { s =>
      val d = atUtc(desde)
      val h = atUtc(hasta)
      s.execute(selectBalance)((d, h, d, h))
    }
