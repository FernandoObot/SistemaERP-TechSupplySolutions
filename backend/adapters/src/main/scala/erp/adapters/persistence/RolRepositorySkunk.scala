package erp.adapters.persistence

import cats.effect.IO
import erp.application.RolRepository
import erp.domain.DomainError
import erp.domain.seguridad.{Rol, RolInput}
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{OffsetDateTime, ZoneOffset}
import java.util.UUID

final class RolRepositorySkunk(db: DbPool) extends RolRepository[IO]:

  private val codec: Codec[Rol] =
    (uuid *: text *: text.opt *: bool *: timestamptz).imap {
      case (id, nombre, descripcion, activo, createdAt) =>
        Rol(id, nombre, descripcion, activo, createdAt.toInstant)
    } { r =>
      (
        r.id,
        r.nombre,
        r.descripcion,
        r.activo,
        OffsetDateTime.ofInstant(r.createdAt, ZoneOffset.UTC)
      )
    }

  private val selectAll: Query[Void, Rol] =
    sql"""
      select id, nombre, descripcion, activo, created_at
      from public.roles where activo order by nombre
    """.query(codec)

  private val selectByNombre: Query[String, UUID] =
    sql"select id from public.roles where nombre = $text".query(uuid)

  private val insert: Query[(String, Option[String]), Rol] =
    sql"""
      insert into public.roles (nombre, descripcion)
      values ($text, ${text.opt})
      returning id, nombre, descripcion, activo, created_at
    """.query(codec)

  def listar: IO[List[Rol]] =
    db.use(s => s.execute(selectAll))

  def crear(input: RolInput): IO[Either[DomainError, Rol]] =
    db.use { s =>
      s.option(selectByNombre)(input.nombre).flatMap {
        case Some(_) =>
          IO.pure(Left(DomainError.Conflict(s"El rol ${input.nombre} ya existe")))
        case None =>
          s.unique(insert)((input.nombre, input.descripcion)).map(Right(_))
      }
    }
