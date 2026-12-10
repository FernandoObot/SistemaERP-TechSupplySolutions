package erp.adapters.persistence

import cats.effect.IO
import erp.application.{EmpleadoRepository, Page}
import erp.domain.EmpleadoId
import erp.domain.maestra.Empleado
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{OffsetDateTime, ZoneOffset}
import java.util.UUID

final class EmpleadoRepositorySkunk(db: DbPool) extends EmpleadoRepository[IO]:

  private val codec: Codec[Empleado] =
    (
      uuid *: text *: text.opt *: text *: text *: numeric *: bool *: int4 *: timestamptz *:
        timestamptz
    ).imap {
      case (id, nombre, email, puesto, departamento, salario, activo, version, createdAt, updatedAt) =>
        Empleado(
          id = EmpleadoId(id),
          nombre = nombre,
          email = email,
          puesto = puesto,
          departamento = departamento,
          salario = salario,
          activo = activo,
          version = version,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant
        )
    } { e =>
      (
        e.id.value,
        e.nombre,
        e.email,
        e.puesto,
        e.departamento,
        e.salario,
        e.activo,
        e.version,
        OffsetDateTime.ofInstant(e.createdAt, ZoneOffset.UTC),
        OffsetDateTime.ofInstant(e.updatedAt, ZoneOffset.UTC)
      )
    }

  private val selectById: Query[UUID, Empleado] =
    sql"""
      select id, nombre, email, puesto, departamento, salario::numeric, activo, version,
             created_at, updated_at
      from public.empleados where id = $uuid
    """.query(codec)

  private val selectPage: Query[(Int, Int), Empleado] =
    sql"""
      select id, nombre, email, puesto, departamento, salario::numeric, activo, version,
             created_at, updated_at
      from public.empleados order by nombre limit $int4 offset $int4
    """.query(codec)

  private val countAll: Query[Void, Long] =
    sql"select count(*) from public.empleados".query(int8)

  private val insert =
    sql"""
      insert into public.empleados (nombre, email, puesto, departamento, salario, activo)
      values ($text, ${text.opt}, $text, $text, $numeric, $bool)
      returning id, nombre, email, puesto, departamento, salario::numeric, activo, version,
                created_at, updated_at
    """.query(codec)

  private val update =
    sql"""
      update public.empleados
      set nombre = $text,
          email = ${text.opt},
          puesto = $text,
          departamento = $text,
          salario = $numeric,
          activo = $bool,
          version = version + 1
      where id = $uuid
      returning id, nombre, email, puesto, departamento, salario::numeric, activo, version,
                created_at, updated_at
    """.query(codec)

  private val softDelete: Query[UUID, UUID] =
    sql"""
      update public.empleados set activo = false, version = version + 1
      where id = $uuid returning id
    """.query(uuid)

  def create(e: Empleado): IO[Empleado] =
    db.use(s =>
      s.unique(insert)((e.nombre, e.email, e.puesto, e.departamento, e.salario, e.activo))
    )

  def find(id: EmpleadoId): IO[Option[Empleado]] =
    db.use(s => s.option(selectById)(id.value))

  def update(id: EmpleadoId, e: Empleado): IO[Option[Empleado]] =
    db.use(s =>
      s.option(update)(
        (e.nombre, e.email, e.puesto, e.departamento, e.salario, e.activo, id.value)
      )
    )

  def softDelete(id: EmpleadoId): IO[Boolean] =
    db.use(s => s.option(softDelete)(id.value).map(_.isDefined))

  def list(page: Int, size: Int): IO[Page[Empleado]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      for
        items <- s.execute(selectPage)((safeSize, safePage * safeSize))
        total <- s.unique(countAll)
      yield Page(items, safePage, safeSize, total)
    }
