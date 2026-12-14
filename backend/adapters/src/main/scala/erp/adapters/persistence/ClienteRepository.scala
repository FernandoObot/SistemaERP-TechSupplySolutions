package erp.adapters.persistence

import cats.effect.IO
import erp.application.{ClienteRepository, Page}
import erp.domain.ClienteId
import erp.domain.maestra.Cliente
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{OffsetDateTime, ZoneOffset}
import java.util.UUID

final class ClienteRepositorySkunk(db: DbPool) extends ClienteRepository[IO]:

  private val codec: Codec[Cliente] =
    (
      uuid *: text *: text.opt *: text.opt *: text.opt *: text.opt *: numeric *: numeric *:
        text.opt *: bool *: int4 *: timestamptz *: timestamptz
    ).imap {
      case (
            id,
            nombre,
            contacto,
            email,
            telefono,
            direccion,
            limiteCredito,
            saldo,
            zonaEntrega,
            activo,
            version,
            createdAt,
            updatedAt
          ) =>
        Cliente(
          id = ClienteId(id),
          nombre = nombre,
          contacto = contacto,
          email = email,
          telefono = telefono,
          direccion = direccion,
          limiteCredito = limiteCredito,
          saldo = saldo,
          zonaEntrega = zonaEntrega,
          activo = activo,
          version = version,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant
        )
    } { c =>
      (
        c.id.value,
        c.nombre,
        c.contacto,
        c.email,
        c.telefono,
        c.direccion,
        c.limiteCredito,
        c.saldo,
        c.zonaEntrega,
        c.activo,
        c.version,
        OffsetDateTime.ofInstant(c.createdAt, ZoneOffset.UTC),
        OffsetDateTime.ofInstant(c.updatedAt, ZoneOffset.UTC)
      )
    }

  private val selectById: Query[UUID, Cliente] =
    sql"""
      select id, nombre, contacto, email, telefono, direccion, limite_credito::numeric, saldo::numeric,
             zona_entrega, activo, version, created_at, updated_at
      from public.clientes
      where id = $uuid
    """.query(codec)

  private val selectPage: Query[(Int, Int), Cliente] =
    sql"""
      select id, nombre, contacto, email, telefono, direccion, limite_credito::numeric, saldo::numeric,
             zona_entrega, activo, version, created_at, updated_at
      from public.clientes
      order by nombre
      limit $int4 offset $int4
    """.query(codec)

  private val countAll: Query[Void, Long] =
    sql"select count(*) from public.clientes".query(int8)

  private val insert =
    sql"""
      insert into public.clientes
        (nombre, contacto, email, telefono, direccion, limite_credito, zona_entrega, activo)
      values ($text, ${text.opt}, ${text.opt}, ${text.opt}, ${text.opt}, $numeric, ${text.opt}, $bool)
      returning id, nombre, contacto, email, telefono, direccion, limite_credito::numeric, saldo::numeric,
                zona_entrega, activo, version, created_at, updated_at
    """.query(codec)

  private val update =
    sql"""
      update public.clientes
      set nombre = $text,
          contacto = ${text.opt},
          email = ${text.opt},
          telefono = ${text.opt},
          direccion = ${text.opt},
          limite_credito = $numeric,
          zona_entrega = ${text.opt},
          activo = $bool,
          version = version + 1
      where id = $uuid
      returning id, nombre, contacto, email, telefono, direccion, limite_credito::numeric, saldo::numeric,
                zona_entrega, activo, version, created_at, updated_at
    """.query(codec)

  private val softDelete: Query[UUID, UUID] =
    sql"""
      update public.clientes
      set activo = false, version = version + 1
      where id = $uuid
      returning id
    """.query(uuid)

  def create(c: Cliente): IO[Cliente] =
    db.use(s =>
      s.unique(insert)(
        (c.nombre, c.contacto, c.email, c.telefono, c.direccion, c.limiteCredito, c.zonaEntrega, c.activo)
      )
    )

  def find(id: ClienteId): IO[Option[Cliente]] =
    db.use(s => s.option(selectById)(id.value))

  def update(id: ClienteId, c: Cliente): IO[Option[Cliente]] =
    db.use(s =>
      s.option(update)(
        (
          c.nombre,
          c.contacto,
          c.email,
          c.telefono,
          c.direccion,
          c.limiteCredito,
          c.zonaEntrega,
          c.activo,
          id.value
        )
      )
    )

  def softDelete(id: ClienteId): IO[Boolean] =
    db.use(s => s.option(softDelete)(id.value).map(_.isDefined))

  def list(page: Int, size: Int): IO[Page[Cliente]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      for
        items <- s.execute(selectPage)((safeSize, safePage * safeSize))
        total <- s.unique(countAll)
      yield Page(items, safePage, safeSize, total)
    }
