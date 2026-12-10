package erp.adapters.persistence

import cats.effect.IO
import erp.application.{Page, PlanCuentaRepository}
import erp.domain.CuentaContableId
import erp.domain.contabilidad.{Naturaleza, PlanCuenta, TipoCuenta}
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{OffsetDateTime, ZoneOffset}
import java.util.UUID

final class PlanCuentaRepositorySkunk(db: DbPool) extends PlanCuentaRepository[IO]:

  private val tipoCodec: Codec[TipoCuenta] =
    text.eimap(
      s => TipoCuenta.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Tipo de cuenta inválido: $s")
    )(_.toString.toUpperCase)

  private val naturalezaCodec: Codec[Naturaleza] =
    text.eimap(
      s => Naturaleza.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Naturaleza inválida: $s")
    )(_.toString.toUpperCase)

  private val codec: Codec[PlanCuenta] =
    (
      uuid *: text *: text *: tipoCodec *: naturalezaCodec *: int4 *: uuid.opt *: bool *: int4 *:
        timestamptz *: timestamptz
    ).imap {
      case (id, codigo, nombre, tipo, naturaleza, nivel, padreId, activa, version, createdAt, updatedAt) =>
        PlanCuenta(
          id = CuentaContableId(id),
          codigo = codigo,
          nombre = nombre,
          tipo = tipo,
          naturaleza = naturaleza,
          nivel = nivel,
          padreId = padreId.map(CuentaContableId(_)),
          activa = activa,
          version = version,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant
        )
    } { c =>
      (
        c.id.value,
        c.codigo,
        c.nombre,
        c.tipo,
        c.naturaleza,
        c.nivel,
        c.padreId.map(_.value),
        c.activa,
        c.version,
        OffsetDateTime.ofInstant(c.createdAt, ZoneOffset.UTC),
        OffsetDateTime.ofInstant(c.updatedAt, ZoneOffset.UTC)
      )
    }

  private val selectById: Query[UUID, PlanCuenta] =
    sql"""
      select id, codigo, nombre, tipo, naturaleza, nivel, padre_id, activa, version,
             created_at, updated_at
      from public.plan_cuentas where id = $uuid
    """.query(codec)

  private val selectPage: Query[(Int, Int), PlanCuenta] =
    sql"""
      select id, codigo, nombre, tipo, naturaleza, nivel, padre_id, activa, version,
             created_at, updated_at
      from public.plan_cuentas order by codigo limit $int4 offset $int4
    """.query(codec)

  private val countAll: Query[Void, Long] =
    sql"select count(*) from public.plan_cuentas".query(int8)

  private val insert =
    sql"""
      insert into public.plan_cuentas (codigo, nombre, tipo, naturaleza, nivel, padre_id, activa)
      values ($text, $text, $text, $text, $int4, ${uuid.opt}, $bool)
      returning id, codigo, nombre, tipo, naturaleza, nivel, padre_id, activa, version,
                created_at, updated_at
    """.query(codec)

  private val update =
    sql"""
      update public.plan_cuentas
      set codigo = $text,
          nombre = $text,
          tipo = $text,
          naturaleza = $text,
          nivel = $int4,
          padre_id = ${uuid.opt},
          activa = $bool,
          version = version + 1
      where id = $uuid
      returning id, codigo, nombre, tipo, naturaleza, nivel, padre_id, activa, version,
                created_at, updated_at
    """.query(codec)

  private val softDelete: Query[UUID, UUID] =
    sql"""
      update public.plan_cuentas set activa = false, version = version + 1
      where id = $uuid returning id
    """.query(uuid)

  def create(c: PlanCuenta): IO[PlanCuenta] =
    db.use(s =>
      s.unique(insert)(
        (
          c.codigo,
          c.nombre,
          c.tipo.toString.toUpperCase,
          c.naturaleza.toString.toUpperCase,
          c.nivel,
          c.padreId.map(_.value),
          c.activa
        )
      )
    )

  def find(id: CuentaContableId): IO[Option[PlanCuenta]] =
    db.use(s => s.option(selectById)(id.value))

  def update(id: CuentaContableId, c: PlanCuenta): IO[Option[PlanCuenta]] =
    db.use(s =>
      s.option(update)(
        (
          c.codigo,
          c.nombre,
          c.tipo.toString.toUpperCase,
          c.naturaleza.toString.toUpperCase,
          c.nivel,
          c.padreId.map(_.value),
          c.activa,
          id.value
        )
      )
    )

  def softDelete(id: CuentaContableId): IO[Boolean] =
    db.use(s => s.option(softDelete)(id.value).map(_.isDefined))

  def list(page: Int, size: Int): IO[Page[PlanCuenta]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      for
        items <- s.execute(selectPage)((safeSize, safePage * safeSize))
        total <- s.unique(countAll)
      yield Page(items, safePage, safeSize, total)
    }
