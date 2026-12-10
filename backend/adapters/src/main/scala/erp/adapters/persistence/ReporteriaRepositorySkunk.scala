package erp.adapters.persistence

import cats.effect.IO
import erp.application.ReporteriaRepository
import erp.domain.reporteria.*
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{Instant, LocalDate, OffsetDateTime, ZoneOffset}

final class ReporteriaRepositorySkunk(db: DbPool) extends ReporteriaRepository[IO]:

  private def atUtc(instant: Instant): OffsetDateTime =
    OffsetDateTime.ofInstant(instant, ZoneOffset.UTC)

  private val ventasHoy: Query[(OffsetDateTime, OffsetDateTime), BigDecimal] =
    sql"""
      select coalesce(sum(total), 0)::numeric from public.facturas
      where fecha >= $timestamptz and fecha < $timestamptz and estado <> 'CANCELADA'
    """.query(numeric)

  private val ventasPeriodo: Query[(OffsetDateTime, OffsetDateTime), BigDecimal] =
    sql"""
      select coalesce(sum(total), 0)::numeric from public.facturas
      where fecha >= $timestamptz and fecha < $timestamptz and estado <> 'CANCELADA'
    """.query(numeric)

  private val facturasPeriodo: Query[(OffsetDateTime, OffsetDateTime), Long] =
    sql"""
      select count(*) from public.facturas
      where fecha >= $timestamptz and fecha < $timestamptz and estado <> 'CANCELADA'
    """.query(int8)

  private val stockBajo: Query[Void, Long] =
    sql"""
      select count(*)
      from public.stock s
      join public.productos p on p.id = s.producto_id
      where p.activo and p.punto_reorden > 0 and s.cantidad <= p.punto_reorden
    """.query(int8)

  private val comprasPendientes: Query[Void, Long] =
    sql"""
      select count(*) from public.ordenes_compra
      where estado in ('BORRADOR','ENVIADA','PARCIAL')
    """.query(int8)

  private val carteraTotal: Query[Void, BigDecimal] =
    sql"""
      select coalesce(sum(saldo), 0)::numeric from public.cuentas_por_cobrar
      where estado = 'PENDIENTE'
    """.query(numeric)

  private val ventasClienteCodec: Codec[VentasPorCliente] =
    (text *: text *: int8 *: numeric).imap {
      case (clienteId, cliente, facturas, total) =>
        VentasPorCliente(clienteId, cliente, facturas, total)
    } { v =>
      (v.clienteId, v.cliente, v.facturas, v.total)
    }

  private val ventasClienteQuery
      : Query[(OffsetDateTime, OffsetDateTime), VentasPorCliente] =
    sql"""
      select c.id::text, c.nombre, count(f.id)::int8, coalesce(sum(f.total), 0)::numeric
      from public.facturas f
      join public.clientes c on c.id = f.cliente_id
      where f.fecha >= $timestamptz and f.fecha < $timestamptz and f.estado <> 'CANCELADA'
      group by c.id, c.nombre
      order by 4 desc
    """.query(ventasClienteCodec)

  private val ventasLineaCodec: Codec[VentasPorLinea] =
    (text *: int8 *: numeric).imap {
      case (linea, cantidad, total) => VentasPorLinea(linea, cantidad, total)
    } { v =>
      (v.linea, v.cantidad, v.total)
    }

  private val ventasLineaQuery
      : Query[(OffsetDateTime, OffsetDateTime), VentasPorLinea] =
    sql"""
      select p.linea, coalesce(sum(d.cantidad), 0)::int8, coalesce(sum(d.subtotal), 0)::numeric
      from public.facturas f
      join public.ordenes_venta ov on ov.id = f.orden_venta_id
      join public.detalles_ov d on d.orden_venta_id = ov.id
      join public.productos p on p.id = d.producto_id
      where f.fecha >= $timestamptz and f.fecha < $timestamptz and f.estado <> 'CANCELADA'
      group by p.linea
      order by 3 desc
    """.query(ventasLineaCodec)

  private val topProductoCodec: Codec[TopProducto] =
    (uuid *: text *: text *: int8 *: numeric).imap {
      case (productoId, sku, nombre, cantidad, total) =>
        TopProducto(productoId.toString, sku, nombre, cantidad, total)
    } { t =>
      (java.util.UUID.fromString(t.productoId), t.sku, t.nombre, t.cantidad, t.total)
    }

  private val topProductosQuery
      : Query[(OffsetDateTime, OffsetDateTime), TopProducto] =
    sql"""
      select p.id, p.sku, p.nombre,
             coalesce(sum(d.cantidad), 0)::int8,
             coalesce(sum(d.subtotal), 0)::numeric
      from public.facturas f
      join public.ordenes_venta ov on ov.id = f.orden_venta_id
      join public.detalles_ov d on d.orden_venta_id = ov.id
      join public.productos p on p.id = d.producto_id
      where f.fecha >= $timestamptz and f.fecha < $timestamptz and f.estado <> 'CANCELADA'
      group by p.id, p.sku, p.nombre
      order by 5 desc
      limit 20
    """.query(topProductoCodec)

  private val carteraCodec: Codec[CarteraItem] =
    (text *: text *: numeric *: numeric *: date.opt *: text *: int8).imap {
      case (factura, cliente, monto, saldo, vencimiento, estado, dias) =>
        CarteraItem(factura, cliente, monto, saldo, vencimiento, estado, dias)
    } { c =>
      (c.factura, c.cliente, c.monto, c.saldo, c.vencimiento, c.estado, c.diasVencido)
    }

  private val carteraQuery: Query[Void, CarteraItem] =
    sql"""
      select f.folio, c.nombre, cc.monto::numeric, cc.saldo::numeric,
             cc.fecha_vencimiento, cc.estado,
             coalesce(greatest(0, current_date - cc.fecha_vencimiento), 0)::int8
      from public.cuentas_por_cobrar cc
      join public.facturas f on f.id = cc.factura_id
      join public.clientes c on c.id = cc.cliente_id
      order by cc.fecha_vencimiento nulls last
    """.query(carteraCodec)

  def dashboard: IO[DashboardResumen] =
    db.use { s =>
      val hoy = LocalDate.now(ZoneOffset.UTC)
      val inicioHoy = atUtc(hoy.atStartOfDay(ZoneOffset.UTC).toInstant)
      val inicioManana = atUtc(hoy.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant)
      val inicioMes = atUtc(hoy.withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant)
      val inicioMesSiguiente = atUtc(hoy.withDayOfMonth(1).plusMonths(1).atStartOfDay(ZoneOffset.UTC).toInstant)
      for
        vHoy <- s.unique(ventasHoy)((inicioHoy, inicioManana))
        vMes <- s.unique(ventasPeriodo)((inicioMes, inicioMesSiguiente))
        fMes <- s.unique(facturasPeriodo)((inicioMes, inicioMesSiguiente))
        bajo <- s.unique(stockBajo)
        compras <- s.unique(comprasPendientes)
        cxc <- s.unique(carteraTotal)
      yield DashboardResumen(vHoy, vMes, bajo, compras, cxc, fMes)
    }

  def ventasPorCliente(desde: Instant, hasta: Instant): IO[List[VentasPorCliente]] =
    db.use(s => s.execute(ventasClienteQuery)((atUtc(desde), atUtc(hasta))))

  def ventasPorLinea(desde: Instant, hasta: Instant): IO[List[VentasPorLinea]] =
    db.use(s => s.execute(ventasLineaQuery)((atUtc(desde), atUtc(hasta))))

  def topProductos(desde: Instant, hasta: Instant): IO[List[TopProducto]] =
    db.use(s => s.execute(topProductosQuery)((atUtc(desde), atUtc(hasta))))

  def cartera: IO[List[CarteraItem]] =
    db.use(s => s.execute(carteraQuery))
