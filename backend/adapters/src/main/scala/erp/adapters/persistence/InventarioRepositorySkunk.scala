package erp.adapters.persistence

import cats.effect.IO
import cats.syntax.all.*
import erp.application.{InventarioRepository, Page}
import erp.domain.*
import erp.domain.inventario.*
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{Instant, OffsetDateTime, ZoneOffset}
import java.util.UUID
import scala.util.Try

final class InventarioRepositorySkunk(db: DbPool) extends InventarioRepository[IO]:

  private def parseUuid(value: String): Option[UUID] =
    Try(UUID.fromString(value)).toOption

  private final case class ProductoResumen(
      id: UUID,
      sku: String,
      nombre: String,
      puntoReorden: Int,
      activo: Boolean
  )

  private final case class StockRow(cantidad: Int, reservado: Int)

  private final case class RotacionRow(
      productoId: UUID,
      sku: String,
      nombre: String,
      entradas: Long,
      salidas: Long,
      stockActual: Long,
      consumoValor: BigDecimal
  )

  private def atUtc(instant: Instant): OffsetDateTime =
    OffsetDateTime.ofInstant(instant, ZoneOffset.UTC)

  // ---------------------------------------------------------------------------
  // Codecs
  // ---------------------------------------------------------------------------

  private val tipoMovimiento: Codec[TipoMovimiento] =
    text.eimap(
      s =>
        TipoMovimiento.values
          .find(_.toString.equalsIgnoreCase(s))
          .toRight(s"Tipo de movimiento inválido: $s")
    )(_.toString.toUpperCase)

  private val tipoAlerta: Codec[TipoAlerta] =
    text.eimap(
      s =>
        TipoAlerta.values
          .find(_.toString.equalsIgnoreCase(s))
          .toRight(s"Tipo de alerta inválido: $s")
    )(_.toString.toUpperCase)

  private val movimientoCodec: Codec[Movimiento] =
    (
      uuid *: uuid *: uuid *: tipoMovimiento *: int4 *: text.opt *: text.opt *: uuid.opt *:
        timestamptz
    ).imap {
      case (id, productoId, almacenId, tipo, cantidad, referencia, motivo, usuarioId, fecha) =>
        Movimiento(
          id = id,
          tipo = tipo,
          productoId = ProductoId(productoId),
          almacenId = AlmacenId(almacenId),
          cantidad = cantidad,
          referencia = referencia,
          motivo = motivo,
          usuarioId = usuarioId.map(_.toString),
          fecha = fecha.toInstant
        )
    } { m =>
      (
        m.id,
        m.productoId.value,
        m.almacenId.value,
        m.tipo,
        m.cantidad,
        m.referencia,
        m.motivo,
        m.usuarioId.flatMap(parseUuid),
        atUtc(m.fecha)
      )
    }

  private val productoResumenCodec: Codec[ProductoResumen] =
    (uuid *: text *: text *: int4 *: bool).imap {
      case (id, sku, nombre, puntoReorden, activo) =>
        ProductoResumen(id, sku, nombre, puntoReorden, activo)
    } { p =>
      (p.id, p.sku, p.nombre, p.puntoReorden, p.activo)
    }

  private val stockRowCodec: Codec[StockRow] =
    (int4 *: int4).imap { case (cantidad, reservado) => StockRow(cantidad, reservado) } { s =>
      (s.cantidad, s.reservado)
    }

  private val stockItemCodec: Codec[StockItem] =
    (
      uuid *: text *: text *: int4 *: uuid *: text *: text *: int4 *: int4 *: timestamptz
    ).imap {
      case (
            productoId,
            sku,
            productoNombre,
            puntoReorden,
            almacenId,
            almacenCodigo,
            almacenNombre,
            cantidad,
            reservado,
            updatedAt
          ) =>
        StockItem(
          productoId = ProductoId(productoId),
          sku = sku,
          productoNombre = productoNombre,
          puntoReorden = puntoReorden,
          almacenId = AlmacenId(almacenId),
          almacenCodigo = almacenCodigo,
          almacenNombre = almacenNombre,
          cantidad = cantidad,
          reservado = reservado,
          actualizadoEn = updatedAt.toInstant
        )
    } { s =>
      (
        s.productoId.value,
        s.sku,
        s.productoNombre,
        s.puntoReorden,
        s.almacenId.value,
        s.almacenCodigo,
        s.almacenNombre,
        s.cantidad,
        s.reservado,
        atUtc(s.actualizadoEn)
      )
    }

  private val alertaCodec: Codec[Alerta] =
    (uuid *: uuid *: uuid *: tipoAlerta *: text *: bool *: timestamptz).imap {
      case (id, productoId, almacenId, tipo, mensaje, atendida, fecha) =>
        Alerta(
          id = id,
          productoId = ProductoId(productoId),
          almacenId = AlmacenId(almacenId),
          tipo = tipo,
          mensaje = mensaje,
          atendida = atendida,
          fecha = fecha.toInstant
        )
    } { a =>
      (
        a.id,
        a.productoId.value,
        a.almacenId.value,
        a.tipo,
        a.mensaje,
        a.atendida,
        atUtc(a.fecha)
      )
    }

  private val conteoCodec: Codec[Conteo] =
    (uuid *: uuid *: text.opt *: timestamptz).imap {
      case (id, almacenId, observaciones, fecha) =>
        Conteo(
          id = id,
          almacenId = AlmacenId(almacenId),
          observaciones = observaciones,
          fecha = fecha.toInstant,
          ajustes = Nil
        )
    } { c =>
      (c.id, c.almacenId.value, c.observaciones, atUtc(c.fecha))
    }

  private val rotacionCodec: Codec[RotacionRow] =
    (uuid *: text *: text *: int8 *: int8 *: int8 *: numeric).imap {
      case (productoId, sku, nombre, entradas, salidas, stockActual, consumoValor) =>
        RotacionRow(productoId, sku, nombre, entradas, salidas, stockActual, consumoValor)
    } { r =>
      (r.productoId, r.sku, r.nombre, r.entradas, r.salidas, r.stockActual, r.consumoValor)
    }

  // ---------------------------------------------------------------------------
  // Queries
  // ---------------------------------------------------------------------------

  private val selectProducto: Query[UUID, ProductoResumen] =
    sql"""
      select id, sku, nombre, punto_reorden, activo
      from public.productos
      where id = $uuid
    """.query(productoResumenCodec)

  private val selectStockForUpdate: Query[(UUID, UUID), StockRow] =
    sql"""
      select cantidad, reservado
      from public.stock
      where producto_id = $uuid and almacen_id = $uuid
      for update
    """.query(stockRowCodec)

  private val sumarStock: Query[(UUID, UUID, Int), Int] =
    sql"""
      insert into public.stock (producto_id, almacen_id, cantidad)
      values ($uuid, $uuid, $int4)
      on conflict (producto_id, almacen_id)
      do update set cantidad = public.stock.cantidad + excluded.cantidad, updated_at = now()
      returning cantidad
    """.query(int4)

  private val fijarStock: Query[(UUID, UUID, Int), Int] =
    sql"""
      insert into public.stock (producto_id, almacen_id, cantidad)
      values ($uuid, $uuid, $int4)
      on conflict (producto_id, almacen_id)
      do update set cantidad = excluded.cantidad, updated_at = now()
      returning cantidad
    """.query(int4)

  private val restarStock: Query[(Int, UUID, UUID, Int), Int] =
    sql"""
      update public.stock
      set cantidad = cantidad - $int4, updated_at = now()
      where producto_id = $uuid and almacen_id = $uuid and cantidad >= $int4
      returning cantidad
    """.query(int4)

  private val insertMovimiento
      : Query[(UUID, UUID, String, Int, Option[String], Option[String], Option[UUID]), Movimiento] =
    sql"""
      insert into public.movimientos_inventario
        (producto_id, almacen_id, tipo, cantidad, referencia, motivo, usuario_id)
      values ($uuid, $uuid, $text, $int4, ${text.opt}, ${text.opt}, ${uuid.opt})
      returning id, producto_id, almacen_id, tipo, cantidad, referencia, motivo, usuario_id, fecha
    """.query(movimientoCodec)

  private val selectMovimientos
      : Query[
        (Option[UUID], Option[UUID], Option[UUID], Option[UUID], Option[String], Option[String], Int, Int),
        Movimiento
      ] =
    sql"""
      select id, producto_id, almacen_id, tipo, cantidad, referencia, motivo, usuario_id, fecha
      from public.movimientos_inventario
      where (${uuid.opt} is null or producto_id = ${uuid.opt})
        and (${uuid.opt} is null or almacen_id = ${uuid.opt})
        and (${text.opt} is null or tipo = ${text.opt})
      order by fecha desc
      limit $int4 offset $int4
    """.query(movimientoCodec)

  private val countMovimientos
      : Query[
        (Option[UUID], Option[UUID], Option[UUID], Option[UUID], Option[String], Option[String]),
        Long
      ] =
    sql"""
      select count(*)
      from public.movimientos_inventario
      where (${uuid.opt} is null or producto_id = ${uuid.opt})
        and (${uuid.opt} is null or almacen_id = ${uuid.opt})
        and (${text.opt} is null or tipo = ${text.opt})
    """.query(int8)

  private val selectStock
      : Query[
        (
            Option[String],
            Option[String],
            Option[String],
            Option[UUID],
            Option[UUID],
            Option[UUID],
            Option[UUID],
            Int,
            Int
        ),
        StockItem
      ] =
    sql"""
      select s.producto_id, p.sku, p.nombre, p.punto_reorden,
             s.almacen_id, a.codigo, a.nombre, s.cantidad, s.reservado, s.updated_at
      from public.stock s
      join public.productos p on p.id = s.producto_id
      join public.almacenes a on a.id = s.almacen_id
      where (${text.opt} is null or p.sku ilike ${text.opt} or p.nombre ilike ${text.opt})
        and (${uuid.opt} is null or s.producto_id = ${uuid.opt})
        and (${uuid.opt} is null or s.almacen_id = ${uuid.opt})
      order by p.nombre, a.codigo
      limit $int4 offset $int4
    """.query(stockItemCodec)

  private val countStock
      : Query[
        (
            Option[String],
            Option[String],
            Option[String],
            Option[UUID],
            Option[UUID],
            Option[UUID],
            Option[UUID]
        ),
        Long
      ] =
    sql"""
      select count(*)
      from public.stock s
      join public.productos p on p.id = s.producto_id
      join public.almacenes a on a.id = s.almacen_id
      where (${text.opt} is null or p.sku ilike ${text.opt} or p.nombre ilike ${text.opt})
        and (${uuid.opt} is null or s.producto_id = ${uuid.opt})
        and (${uuid.opt} is null or s.almacen_id = ${uuid.opt})
    """.query(int8)

  private val selectAlertas: Query[(Boolean, Int, Int), Alerta] =
    sql"""
      select id, producto_id, almacen_id, tipo, mensaje, atendida, fecha
      from public.alertas_inventario
      where ($bool = false or atendida = false)
      order by fecha desc
      limit $int4 offset $int4
    """.query(alertaCodec)

  private val countAlertas: Query[Boolean, Long] =
    sql"""
      select count(*)
      from public.alertas_inventario
      where ($bool = false or atendida = false)
    """.query(int8)

  private val marcarAlertaAtendida: Query[UUID, UUID] =
    sql"""
      update public.alertas_inventario
      set atendida = true
      where id = $uuid
      returning id
    """.query(uuid)

  private val insertAlertaStockBajo: Command[(UUID, UUID, String, UUID, UUID)] =
    sql"""
      insert into public.alertas_inventario (producto_id, almacen_id, tipo, mensaje)
      select $uuid, $uuid, 'STOCK_BAJO', $text
      where not exists (
        select 1
        from public.alertas_inventario
        where producto_id = $uuid
          and almacen_id = $uuid
          and tipo = 'STOCK_BAJO'
          and atendida = false
      )
    """.command

  private val resolverAlertasStockBajo: Command[(UUID, UUID)] =
    sql"""
      update public.alertas_inventario
      set atendida = true
      where producto_id = $uuid
        and almacen_id = $uuid
        and tipo = 'STOCK_BAJO'
        and atendida = false
    """.command

  private val insertConteo: Query[(UUID, Option[String], Option[String]), Conteo] =
    sql"""
      insert into public.conteos (almacen_id, observaciones, usuario_id)
      values ($uuid, ${text.opt}, ${text.opt})
      returning id, almacen_id, observaciones, fecha
    """.query(conteoCodec)

  private val insertDetalleConteo: Command[(UUID, UUID, Int, Int, Int, Boolean)] =
    sql"""
      insert into public.detalles_conteo
        (conteo_id, producto_id, stock_anterior, cantidad_fisica, diferencia, ajustado)
      values ($uuid, $uuid, $int4, $int4, $int4, $bool)
    """.command

  private val selectRotacion
      : Query[(Option[UUID], Option[UUID], OffsetDateTime, OffsetDateTime, Option[UUID], Option[UUID]), RotacionRow] =
    sql"""
      select p.id, p.sku, p.nombre,
             coalesce(sum(case when m.tipo = 'ENTRADA' then m.cantidad else 0 end), 0)::int8,
             coalesce(sum(case when m.tipo = 'SALIDA' then m.cantidad else 0 end), 0)::int8,
             coalesce((
               select sum(s.cantidad)
               from public.stock s
               where s.producto_id = p.id
                 and (${uuid.opt} is null or s.almacen_id = ${uuid.opt})
             ), 0)::int8,
             (coalesce(sum(case when m.tipo = 'SALIDA' then m.cantidad else 0 end), 0) * p.precio)::numeric
      from public.productos p
      left join public.movimientos_inventario m
        on m.producto_id = p.id
       and m.fecha >= $timestamptz
       and m.fecha < $timestamptz
       and (${uuid.opt} is null or m.almacen_id = ${uuid.opt})
      where p.activo
      group by p.id, p.sku, p.nombre, p.precio
      order by 7 desc
    """.query(rotacionCodec)

  // ---------------------------------------------------------------------------
  // Movimientos
  // ---------------------------------------------------------------------------

  def registrarMovimiento(
      input: MovimientoInput,
      usuario: Option[String]
  ): IO[Either[DomainError, Movimiento]] =
    db.transaction { s =>
      s.option(selectProducto)(input.productoId.value).flatMap {
        case None =>
          IO.pure(Left(DomainError.NotFound("Producto", input.productoId.value.toString)))
        case Some(producto) if !producto.activo =>
          IO.pure(Left(DomainError.Business(s"El producto ${producto.sku} está inactivo")))
        case Some(producto) =>
          input.tipo match
            case TipoMovimiento.Entrada =>
              sumar(s, producto, input, input.cantidad, usuario)
            case TipoMovimiento.Salida =>
              restar(s, producto, input, input.cantidad, usuario)
            case TipoMovimiento.Ajuste =>
              if input.cantidad > 0 then sumar(s, producto, input, input.cantidad, usuario)
              else restar(s, producto, input, -input.cantidad, usuario)
      }
    }

  private def sumar(
      s: Session[IO],
      producto: ProductoResumen,
      input: MovimientoInput,
      cantidad: Int,
      usuario: Option[String]
  ): IO[Either[DomainError, Movimiento]] =
    for
      nueva <- s.unique(sumarStock)((input.productoId.value, input.almacenId.value, cantidad))
      mov <- s.unique(insertMovimiento)(
        (
          input.productoId.value,
          input.almacenId.value,
          input.tipo.toString.toUpperCase,
          cantidad,
          input.referencia,
          input.motivo,
          usuario.flatMap(parseUuid)
        )
      )
      _ <- aplicarUmbral(s, producto, input.almacenId, nueva)
    yield Right(mov)

  private def restar(
      s: Session[IO],
      producto: ProductoResumen,
      input: MovimientoInput,
      cantidad: Int,
      usuario: Option[String]
  ): IO[Either[DomainError, Movimiento]] =
    s.option(selectStockForUpdate)((input.productoId.value, input.almacenId.value)).flatMap {
      case None =>
        IO.pure(
          Left(
            DomainError.Business(
              s"No hay stock registrado para ${producto.sku} en el almacén indicado"
            )
          )
        )
      case Some(stock) =>
        val disponible = stock.cantidad - stock.reservado
        if disponible < cantidad then
          IO.pure(
            Left(
              DomainError.Business(
                s"Stock insuficiente para ${producto.sku}: disponible=$disponible, solicitado=$cantidad"
              )
            )
          )
        else
          for
            nueva <- s.unique(restarStock)((cantidad, input.productoId.value, input.almacenId.value, cantidad))
            mov <- s.unique(insertMovimiento)(
              (
                input.productoId.value,
                input.almacenId.value,
                input.tipo.toString.toUpperCase,
                cantidad,
                input.referencia,
                input.motivo,
                usuario.flatMap(parseUuid)
              )
            )
            _ <- aplicarUmbral(s, producto, input.almacenId, nueva)
          yield Right(mov)
    }

  private def aplicarUmbral(
      s: Session[IO],
      producto: ProductoResumen,
      almacenId: AlmacenId,
      stockActual: Int
  ): IO[Unit] =
    if producto.puntoReorden > 0 && stockActual <= producto.puntoReorden then
      val mensaje =
        s"Stock bajo de ${producto.sku} (${producto.nombre}): actual=$stockActual, punto de reorden=${producto.puntoReorden}"
      s.execute(insertAlertaStockBajo)(
        (producto.id, almacenId.value, mensaje, producto.id, almacenId.value)
      ).void
    else s.execute(resolverAlertasStockBajo)((producto.id, almacenId.value)).void

  def listMovimientos(
      productoId: Option[ProductoId],
      almacenId: Option[AlmacenId],
      tipo: Option[TipoMovimiento],
      page: Int,
      size: Int
  ): IO[Page[Movimiento]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      val prod = productoId.map(_.value)
      val alm = almacenId.map(_.value)
      val tipoText = tipo.map(_.toString.toUpperCase)
      val offset = safePage * safeSize
      for
        items <- s.execute(selectMovimientos)(
          (prod, prod, alm, alm, tipoText, tipoText, safeSize, offset)
        )
        total <- s.unique(countMovimientos)((prod, prod, alm, alm, tipoText, tipoText))
      yield Page(items, safePage, safeSize, total)
    }

  def listStock(
      q: Option[String],
      productoId: Option[ProductoId],
      almacenId: Option[AlmacenId],
      page: Int,
      size: Int
  ): IO[Page[StockItem]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      val pattern = q.map(_.trim).filter(_.nonEmpty).map(v => s"%$v%")
      val prod = productoId.map(_.value)
      val alm = almacenId.map(_.value)
      val offset = safePage * safeSize
      for
        items <- s.execute(selectStock)(
          (pattern, pattern, pattern, prod, prod, alm, alm, safeSize, offset)
        )
        total <- s.unique(countStock)((pattern, pattern, pattern, prod, prod, alm, alm))
      yield Page(items, safePage, safeSize, total)
    }

  def listAlertas(pendientes: Boolean, page: Int, size: Int): IO[Page[Alerta]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      val offset = safePage * safeSize
      for
        items <- s.execute(selectAlertas)((pendientes, safeSize, offset))
        total <- s.unique(countAlertas)(pendientes)
      yield Page(items, safePage, safeSize, total)
    }

  def atenderAlerta(id: UUID): IO[Boolean] =
    db.use(s => s.option(marcarAlertaAtendida)(id).map(_.isDefined))

  // ---------------------------------------------------------------------------
  // Conteos
  // ---------------------------------------------------------------------------

  def registrarConteo(
      input: ConteoInput,
      usuario: Option[String]
  ): IO[Either[DomainError, Conteo]] =
    db.transaction { s =>
      val productos = input.items.traverse(item => s.option(selectProducto)(item.productoId.value))
      productos.flatMap { encontrados =>
        val faltantes = encontrados.zip(input.items).collect {
          case (None, item) => item.productoId.value.toString
        }
        if faltantes.nonEmpty then
          IO.pure(
            Left(DomainError.Business(s"Productos inexistentes en el conteo: ${faltantes.mkString(", ")}"))
          )
        else
          for
            conteo <- s.unique(insertConteo)(
              (input.almacenId.value, input.observaciones, usuario)
            )
            ajustes <- input.items.traverse { item =>
              aplicarConteo(s, conteo.id, item, input.almacenId, usuario)
            }
          yield Right(conteo.copy(ajustes = ajustes))
      }
    }

  private def aplicarConteo(
      s: Session[IO],
      conteoId: UUID,
      item: ConteoItemInput,
      almacenId: AlmacenId,
      usuario: Option[String]
  ): IO[ConteoAjuste] =
    for
      actual <- s.option(selectStockForUpdate)((item.productoId.value, almacenId.value))
      anterior = actual.map(_.cantidad).getOrElse(0)
      delta = Inventario.diferencia(anterior, item.cantidadFisica)
      _ <- s.unique(fijarStock)((item.productoId.value, almacenId.value, item.cantidadFisica))
      producto <- s.unique(selectProducto)(item.productoId.value)
      _ <-
        if delta == 0 then IO.unit
        else
          s.unique(insertMovimiento)(
            (
              item.productoId.value,
              almacenId.value,
              TipoMovimiento.Ajuste.toString.toUpperCase,
              math.abs(delta),
              Some(s"CONTEO-${conteoId}"),
              Some(s"Conteo cíclico: sistema=$anterior, físico=${item.cantidadFisica}"),
              usuario.flatMap(parseUuid)
            )
          ).void
      _ <- s.execute(insertDetalleConteo)(
        (conteoId, item.productoId.value, anterior, item.cantidadFisica, delta, delta != 0)
      )
      _ <- aplicarUmbral(s, producto, almacenId, item.cantidadFisica)
    yield ConteoAjuste(
      productoId = item.productoId,
      stockAnterior = anterior,
      cantidadFisica = item.cantidadFisica,
      diferencia = delta,
      ajustado = delta != 0
    )

  // ---------------------------------------------------------------------------
  // Reportes
  // ---------------------------------------------------------------------------

  def reporteRotacion(
      desde: Instant,
      hasta: Instant,
      almacenId: Option[AlmacenId]
  ): IO[List[RotacionItem]] =
    db.use { s =>
      val alm = almacenId.map(_.value)
      s.execute(selectRotacion)((alm, alm, atUtc(desde), atUtc(hasta), alm, alm)).map {
        _.map { r =>
          RotacionItem(
            productoId = ProductoId(r.productoId),
            sku = r.sku,
            nombre = r.nombre,
            entradas = r.entradas,
            salidas = r.salidas,
            stockActual = r.stockActual,
            consumoValor = r.consumoValor,
            claseAbc = ""
          )
        }
      }
    }
