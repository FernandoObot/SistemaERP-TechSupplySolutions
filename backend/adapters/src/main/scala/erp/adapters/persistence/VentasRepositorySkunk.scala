package erp.adapters.persistence

import cats.effect.IO
import cats.syntax.all.*
import erp.application.{Page, VentasRepository}
import erp.domain.*
import erp.domain.ventas.*
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.time.{Instant, LocalDate, OffsetDateTime, ZoneOffset}
import java.util.UUID

final class VentasRepositorySkunk(db: DbPool) extends VentasRepository[IO]:

  private final case class ClienteCredito(limiteCredito: BigDecimal, saldo: BigDecimal, activo: Boolean)
  private final case class StockRow(cantidad: Int, reservado: Int)

  private def atUtc(instant: Instant): OffsetDateTime =
    OffsetDateTime.ofInstant(instant, ZoneOffset.UTC)

  // ---------------------------------------------------------------------------
  // Codecs
  // ---------------------------------------------------------------------------

  private val estadoCotizacion: Codec[EstadoCotizacion] =
    text.eimap(
      s => EstadoCotizacion.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Estado de cotización inválido: $s")
    )(_.toString.toUpperCase)

  private val estadoOrden: Codec[EstadoOrdenVenta] =
    text.eimap(
      s => EstadoOrdenVenta.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Estado de OV inválido: $s")
    )(_.toString.toUpperCase)

  private val estadoFactura: Codec[EstadoFactura] =
    text.eimap(
      s => EstadoFactura.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Estado de factura inválido: $s")
    )(_.toString.toUpperCase)

  private val estadoCuenta: Codec[EstadoCuentaCobrar] =
    text.eimap(
      s => EstadoCuentaCobrar.values.find(_.toString.equalsIgnoreCase(s)).toRight(s"Estado de cuenta inválido: $s")
    )(_.toString.toUpperCase)

  private val detalleCodec: Codec[DetalleVenta] =
    (uuid *: uuid *: int4 *: numeric *: numeric *: numeric).imap {
      case (id, productoId, cantidad, precioUnitario, descuento, subtotal) =>
        DetalleVenta(id, ProductoId(productoId), cantidad, precioUnitario, descuento, subtotal)
    } { d =>
      (d.id, d.productoId.value, d.cantidad, d.precioUnitario, d.descuento, d.subtotal)
    }

  private val cotizacionCodec: Codec[Cotizacion] =
    (
      uuid *: text *: uuid *: timestamptz *: date *: estadoCotizacion *: numeric *: numeric *:
        numeric *: text.opt *: int4 *: timestamptz *: timestamptz
    ).imap {
      case (
            id,
            folio,
            clienteId,
            fecha,
            vigencia,
            estado,
            subtotal,
            impuestos,
            total,
            observaciones,
            version,
            createdAt,
            updatedAt
          ) =>
        Cotizacion(
          id = CotizacionId(id),
          folio = folio,
          clienteId = ClienteId(clienteId),
          fecha = fecha.toInstant,
          vigencia = vigencia,
          estado = estado,
          subtotal = subtotal,
          impuestos = impuestos,
          total = total,
          observaciones = observaciones,
          version = version,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant,
          detalles = Nil
        )
    } { c =>
      (
        c.id.value,
        c.folio,
        c.clienteId.value,
        atUtc(c.fecha),
        c.vigencia,
        c.estado,
        c.subtotal,
        c.impuestos,
        c.total,
        c.observaciones,
        c.version,
        atUtc(c.createdAt),
        atUtc(c.updatedAt)
      )
    }

  private val ordenCodec: Codec[OrdenVenta] =
    (
      uuid *: text *: uuid *: uuid.opt *: uuid *: timestamptz *: estadoOrden *: numeric *:
        numeric *: numeric *: text.opt *: int4 *: timestamptz *: timestamptz
    ).imap {
      case (
            id,
            folio,
            clienteId,
            cotizacionId,
            almacenId,
            fecha,
            estado,
            subtotal,
            impuestos,
            total,
            observaciones,
            version,
            createdAt,
            updatedAt
          ) =>
        OrdenVenta(
          id = OrdenVentaId(id),
          folio = folio,
          clienteId = ClienteId(clienteId),
          cotizacionId = cotizacionId.map(CotizacionId(_)),
          almacenId = AlmacenId(almacenId),
          fecha = fecha.toInstant,
          estado = estado,
          subtotal = subtotal,
          impuestos = impuestos,
          total = total,
          observaciones = observaciones,
          version = version,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant,
          detalles = Nil
        )
    } { o =>
      (
        o.id.value,
        o.folio,
        o.clienteId.value,
        o.cotizacionId.map(_.value),
        o.almacenId.value,
        atUtc(o.fecha),
        o.estado,
        o.subtotal,
        o.impuestos,
        o.total,
        o.observaciones,
        o.version,
        atUtc(o.createdAt),
        atUtc(o.updatedAt)
      )
    }

  private val facturaCodec: Codec[Factura] =
    (
      uuid *: text *: uuid *: uuid *: timestamptz *: numeric *: numeric *: numeric *:
        estadoFactura *: int4 *: timestamptz *: timestamptz
    ).imap {
      case (id, folio, ordenId, clienteId, fecha, subtotal, impuestos, total, estado, version, createdAt, updatedAt) =>
        Factura(
          id = FacturaId(id),
          folio = folio,
          ordenVentaId = OrdenVentaId(ordenId),
          clienteId = ClienteId(clienteId),
          fecha = fecha.toInstant,
          subtotal = subtotal,
          impuestos = impuestos,
          total = total,
          estado = estado,
          version = version,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant
        )
    } { f =>
      (
        f.id.value,
        f.folio,
        f.ordenVentaId.value,
        f.clienteId.value,
        atUtc(f.fecha),
        f.subtotal,
        f.impuestos,
        f.total,
        f.estado,
        f.version,
        atUtc(f.createdAt),
        atUtc(f.updatedAt)
      )
    }

  private val cuentaCodec: Codec[CuentaPorCobrar] =
    (
      uuid *: uuid *: uuid *: numeric *: numeric *: estadoCuenta *: date.opt *: timestamptz *:
        timestamptz
    ).imap {
      case (id, facturaId, clienteId, monto, saldo, estado, vencimiento, createdAt, updatedAt) =>
        CuentaPorCobrar(
          id = CuentaCobrarId(id),
          facturaId = FacturaId(facturaId),
          clienteId = ClienteId(clienteId),
          monto = monto,
          saldo = saldo,
          estado = estado,
          fechaVencimiento = vencimiento,
          createdAt = createdAt.toInstant,
          updatedAt = updatedAt.toInstant
        )
    } { c =>
      (
        c.id.value,
        c.facturaId.value,
        c.clienteId.value,
        c.monto,
        c.saldo,
        c.estado,
        c.fechaVencimiento,
        atUtc(c.createdAt),
        atUtc(c.updatedAt)
      )
    }

  private val pagoCodec: Codec[Pago] =
    (uuid *: uuid *: numeric *: text *: text.opt *: timestamptz).imap {
      case (id, cuentaId, monto, medio, referencia, fecha) =>
        Pago(id, CuentaCobrarId(cuentaId), monto, fecha.toInstant, medio, referencia)
    } { p =>
      (p.id, p.cuentaId.value, p.monto, p.medio, p.referencia, atUtc(p.fecha))
    }

  private val clienteCreditoCodec: Codec[ClienteCredito] =
    (numeric *: numeric *: bool).imap {
      case (limite, saldo, activo) => ClienteCredito(limite, saldo, activo)
    } { c =>
      (c.limiteCredito, c.saldo, c.activo)
    }

  private val stockRowCodec: Codec[StockRow] =
    (int4 *: int4).imap { case (cantidad, reservado) => StockRow(cantidad, reservado) } { s =>
      (s.cantidad, s.reservado)
    }

  // ---------------------------------------------------------------------------
  // Cotizaciones
  // ---------------------------------------------------------------------------

  private val insertCotizacion: Query[(UUID, LocalDate, BigDecimal, BigDecimal, BigDecimal, Option[String]), Cotizacion] =
    sql"""
      insert into public.cotizaciones
        (cliente_id, vigencia, subtotal, impuestos, total, observaciones)
      values ($uuid, $date, $numeric, $numeric, $numeric, ${text.opt})
      returning id, folio, cliente_id, fecha, vigencia, estado, subtotal::numeric, impuestos::numeric, total::numeric,
                observaciones, version, created_at, updated_at
    """.query(cotizacionCodec)

  private val selectCotizacion: Query[UUID, Cotizacion] =
    sql"""
      select id, folio, cliente_id, fecha, vigencia, estado, subtotal::numeric, impuestos::numeric, total::numeric,
             observaciones, version, created_at, updated_at
      from public.cotizaciones where id = $uuid
    """.query(cotizacionCodec)

  private val selectCotizacionesPage: Query[(Int, Int), Cotizacion] =
    sql"""
      select id, folio, cliente_id, fecha, vigencia, estado, subtotal::numeric, impuestos::numeric, total::numeric,
             observaciones, version, created_at, updated_at
      from public.cotizaciones order by fecha desc limit $int4 offset $int4
    """.query(cotizacionCodec)

  private val countCotizaciones: Query[Void, Long] =
    sql"select count(*) from public.cotizaciones".query(int8)

  private val insertDetalleCotizacion: Query[(UUID, UUID, Int, BigDecimal, BigDecimal, BigDecimal), DetalleVenta] =
    sql"""
      insert into public.detalles_cotizacion
        (cotizacion_id, producto_id, cantidad, precio_unitario, descuento, subtotal)
      values ($uuid, $uuid, $int4, $numeric, $numeric, $numeric)
      returning id, producto_id, cantidad, precio_unitario::numeric, descuento::numeric, subtotal::numeric
    """.query(detalleCodec)

  private val selectDetallesCotizacion: Query[UUID, DetalleVenta] =
    sql"""
      select id, producto_id, cantidad, precio_unitario::numeric, descuento::numeric, subtotal::numeric
      from public.detalles_cotizacion where cotizacion_id = $uuid order by id
    """.query(detalleCodec)

  private val updateEstadoCotizacion: Command[(String, UUID)] =
    sql"""
      update public.cotizaciones set estado = $text, version = version + 1 where id = $uuid
    """.command

  // ---------------------------------------------------------------------------
  // Órdenes de venta
  // ---------------------------------------------------------------------------

  private val insertOrden: Query[(UUID, Option[UUID], UUID, BigDecimal, BigDecimal, BigDecimal, Option[String]), OrdenVenta] =
    sql"""
      insert into public.ordenes_venta
        (cliente_id, cotizacion_id, almacen_id, subtotal, impuestos, total, observaciones)
      values ($uuid, ${uuid.opt}, $uuid, $numeric, $numeric, $numeric, ${text.opt})
      returning id, folio, cliente_id, cotizacion_id, almacen_id, fecha, estado, subtotal::numeric,
                impuestos::numeric, total::numeric, observaciones, version, created_at, updated_at
    """.query(ordenCodec)

  private val selectOrden: Query[UUID, OrdenVenta] =
    sql"""
      select id, folio, cliente_id, cotizacion_id, almacen_id, fecha, estado, subtotal::numeric,
             impuestos::numeric, total::numeric, observaciones, version, created_at, updated_at
      from public.ordenes_venta where id = $uuid
    """.query(ordenCodec)

  private val selectOrdenesPage: Query[(Int, Int), OrdenVenta] =
    sql"""
      select id, folio, cliente_id, cotizacion_id, almacen_id, fecha, estado, subtotal::numeric,
             impuestos::numeric, total::numeric, observaciones, version, created_at, updated_at
      from public.ordenes_venta order by fecha desc limit $int4 offset $int4
    """.query(ordenCodec)

  private val countOrdenes: Query[Void, Long] =
    sql"select count(*) from public.ordenes_venta".query(int8)

  private val insertDetalleOV: Query[(UUID, UUID, Int, BigDecimal, BigDecimal, BigDecimal), DetalleVenta] =
    sql"""
      insert into public.detalles_ov
        (orden_venta_id, producto_id, cantidad, precio_unitario, descuento, subtotal)
      values ($uuid, $uuid, $int4, $numeric, $numeric, $numeric)
      returning id, producto_id, cantidad, precio_unitario::numeric, descuento::numeric, subtotal::numeric
    """.query(detalleCodec)

  private val selectDetallesOV: Query[UUID, DetalleVenta] =
    sql"""
      select id, producto_id, cantidad, precio_unitario::numeric, descuento::numeric, subtotal::numeric
      from public.detalles_ov where orden_venta_id = $uuid order by id
    """.query(detalleCodec)

  private val updateEstadoOrden: Command[(String, UUID)] =
    sql"""
      update public.ordenes_venta set estado = $text, version = version + 1 where id = $uuid
    """.command

  private val selectClienteCredito: Query[UUID, ClienteCredito] =
    sql"select limite_credito::numeric, saldo::numeric, activo from public.clientes where id = $uuid"
      .query(clienteCreditoCodec)

  private val selectComprometido: Query[UUID, BigDecimal] =
    sql"""
      select coalesce(sum(total), 0)::numeric
      from public.ordenes_venta
      where cliente_id = $uuid and estado = 'CONFIRMADA'
    """.query(numeric)

  private val selectStockForUpdate: Query[(UUID, UUID), StockRow] =
    sql"""
      select cantidad, reservado from public.stock
      where producto_id = $uuid and almacen_id = $uuid
      for update
    """.query(stockRowCodec)

  private val reservarStock: Command[(Int, UUID, UUID)] =
    sql"""
      update public.stock
      set reservado = reservado + $int4, updated_at = now()
      where producto_id = $uuid and almacen_id = $uuid
    """.command

  private val descontarStock: Command[(Int, Int, UUID, UUID, Int, Int)] =
    sql"""
      update public.stock
      set cantidad = cantidad - $int4,
          reservado = reservado - $int4,
          updated_at = now()
      where producto_id = $uuid and almacen_id = $uuid
        and cantidad >= $int4 and reservado >= $int4
    """.command

  private val insertMovimientoSalida: Command[(UUID, UUID, Int, String)] =
    sql"""
      insert into public.movimientos_inventario
        (producto_id, almacen_id, tipo, cantidad, referencia, motivo)
      values ($uuid, $uuid, 'SALIDA', $int4, $text, 'Facturación de orden de venta')
    """.command

  // ---------------------------------------------------------------------------
  // Facturas, cuentas por cobrar y pagos
  // ---------------------------------------------------------------------------

  private val insertFactura: Query[(UUID, UUID, BigDecimal, BigDecimal, BigDecimal), Factura] =
    sql"""
      insert into public.facturas
        (orden_venta_id, cliente_id, subtotal, impuestos, total)
      values ($uuid, $uuid, $numeric, $numeric, $numeric)
      returning id, folio, orden_venta_id, cliente_id, fecha, subtotal::numeric, impuestos::numeric, total::numeric,
                estado, version, created_at, updated_at
    """.query(facturaCodec)

  private val selectFacturasPage: Query[(Int, Int), Factura] =
    sql"""
      select id, folio, orden_venta_id, cliente_id, fecha, subtotal::numeric, impuestos::numeric, total::numeric,
             estado, version, created_at, updated_at
      from public.facturas order by fecha desc limit $int4 offset $int4
    """.query(facturaCodec)

  private val countFacturas: Query[Void, Long] =
    sql"select count(*) from public.facturas".query(int8)

  private val insertCuenta: Query[(UUID, UUID, BigDecimal, BigDecimal, Option[LocalDate]), CuentaPorCobrar] =
    sql"""
      insert into public.cuentas_por_cobrar
        (factura_id, cliente_id, monto, saldo, fecha_vencimiento)
      values ($uuid, $uuid, $numeric, $numeric, ${date.opt})
      returning id, factura_id, cliente_id, monto::numeric, saldo::numeric, estado, fecha_vencimiento,
                created_at, updated_at
    """.query(cuentaCodec)

  private val selectCuentasPage: Query[(Int, Int), CuentaPorCobrar] =
    sql"""
      select id, factura_id, cliente_id, monto::numeric, saldo::numeric, estado, fecha_vencimiento,
             created_at, updated_at
      from public.cuentas_por_cobrar order by created_at desc limit $int4 offset $int4
    """.query(cuentaCodec)

  private val countCuentas: Query[Void, Long] =
    sql"select count(*) from public.cuentas_por_cobrar".query(int8)

  private val selectCuentaById: Query[UUID, CuentaPorCobrar] =
    sql"""
      select id, factura_id, cliente_id, monto::numeric, saldo::numeric, estado, fecha_vencimiento,
             created_at, updated_at
      from public.cuentas_por_cobrar where id = $uuid
    """.query(cuentaCodec)

  private val insertPago: Query[(UUID, BigDecimal, String, Option[String]), Pago] =
    sql"""
      insert into public.pagos (cuenta_id, monto, medio, referencia)
      values ($uuid, $numeric, $text, ${text.opt})
      returning id, cuenta_id, monto::numeric, medio, referencia, fecha
    """.query(pagoCodec)

  private val updateCuenta: Command[(BigDecimal, String, UUID)] =
    sql"""
      update public.cuentas_por_cobrar
      set saldo = $numeric, estado = $text, updated_at = now()
      where id = $uuid
    """.command

  private val sumarSaldoCliente: Command[(BigDecimal, UUID)] =
    sql"update public.clientes set saldo = saldo + $numeric where id = $uuid".command

  private val restarSaldoCliente: Command[(BigDecimal, UUID)] =
    sql"update public.clientes set saldo = saldo - $numeric where id = $uuid".command

  // ---------------------------------------------------------------------------
  // Implementación
  // ---------------------------------------------------------------------------

  def createCotizacion(input: CotizacionInput): IO[Either[DomainError, Cotizacion]] =
    db.transaction { s =>
      s.option(selectClienteCredito)(input.clienteId.value).flatMap {
        case None =>
          IO.pure(Left(DomainError.NotFound("Cliente", input.clienteId.value.toString)))
        case Some(cliente) if !cliente.activo =>
          IO.pure(Left(DomainError.Business("El cliente está inactivo")))
        case Some(_) =>
          val totales = Ventas.calcular(input.detalles)
          for
            cot <- s.unique(insertCotizacion)(
              (
                input.clienteId.value,
                input.vigencia,
                totales.subtotal,
                totales.impuestos,
                totales.total,
                input.observaciones
              )
            )
            detalles <- input.detalles.traverse { d =>
              s.unique(insertDetalleCotizacion)(
                (
                  cot.id.value,
                  d.productoId.value,
                  d.cantidad,
                  d.precioUnitario,
                  d.descuento,
                  Ventas.subtotalLinea(d.cantidad, d.precioUnitario, d.descuento)
                )
              )
            }
          yield Right(cot.copy(detalles = detalles))
      }
    }

  def findCotizacion(id: CotizacionId): IO[Option[Cotizacion]] =
    db.use { s =>
      for
        cot <- s.option(selectCotizacion)(id.value)
        detalles <- cot.fold(IO.pure(List.empty[DetalleVenta]))(_ => s.execute(selectDetallesCotizacion)(id.value))
      yield cot.map(_.copy(detalles = detalles))
    }

  def listCotizaciones(page: Int, size: Int): IO[Page[Cotizacion]] =
    pageOf(selectCotizacionesPage, countCotizaciones, page, size)

  def convertirCotizacion(id: CotizacionId, almacenId: AlmacenId): IO[Either[DomainError, OrdenVenta]] =
    db.transaction { s =>
      s.option(selectCotizacion)(id.value).flatMap {
        case None => IO.pure(Left(DomainError.NotFound("Cotización", id.value.toString)))
        case Some(cot) if cot.estado == EstadoCotizacion.Convertida =>
          IO.pure(Left(DomainError.Conflict(s"La cotización ${cot.folio} ya fue convertida")))
        case Some(cot) if !Ventas.vigente(cot.vigencia) =>
          IO.pure(Left(DomainError.Business(s"La cotización ${cot.folio} está vencida")))
        case Some(cot) =>
          for
            detalles <- s.execute(selectDetallesCotizacion)(cot.id.value)
            ov <- s.unique(insertOrden)(
              (
                cot.clienteId.value,
                Some(cot.id.value),
                almacenId.value,
                cot.subtotal,
                cot.impuestos,
                cot.total,
                cot.observaciones
              )
            )
            nuevos <- detalles.traverse { d =>
              s.unique(insertDetalleOV)(
                (ov.id.value, d.productoId.value, d.cantidad, d.precioUnitario, d.descuento, d.subtotal)
              )
            }
            _ <- s.execute(updateEstadoCotizacion)(("CONVERTIDA", cot.id.value))
          yield Right(ov.copy(detalles = nuevos))
      }
    }

  def findOrdenVenta(id: OrdenVentaId): IO[Option[OrdenVenta]] =
    db.use { s =>
      for
        ov <- s.option(selectOrden)(id.value)
        detalles <- ov.fold(IO.pure(List.empty[DetalleVenta]))(_ => s.execute(selectDetallesOV)(id.value))
      yield ov.map(_.copy(detalles = detalles))
    }

  def listOrdenesVenta(page: Int, size: Int): IO[Page[OrdenVenta]] =
    pageOf(selectOrdenesPage, countOrdenes, page, size)

  def confirmarOrden(id: OrdenVentaId): IO[Either[DomainError, OrdenVenta]] =
    db.transaction { s =>
      s.option(selectOrden)(id.value).flatMap {
        case None => IO.pure(Left(DomainError.NotFound("Orden de venta", id.value.toString)))
        case Some(ov) if ov.estado != EstadoOrdenVenta.Borrador =>
          IO.pure(Left(DomainError.Conflict(s"La OV ${ov.folio} no está en borrador")))
        case Some(ov) =>
          for
            detalles <- s.execute(selectDetallesOV)(ov.id.value)
            creditoOpt <- s.option(selectClienteCredito)(ov.clienteId.value)
            comprometido <- s.unique(selectComprometido)(ov.clienteId.value)
            result <- creditoOpt match
              case None =>
                IO.pure(Left(DomainError.NotFound("Cliente", ov.clienteId.value.toString)))
              case Some(cliente) if !cliente.activo =>
                IO.pure(Left(DomainError.Business("El cliente está inactivo")))
              case Some(cliente) =>
                val disponible = Ventas.creditoDisponible(cliente.limiteCredito, cliente.saldo, comprometido)
                if ov.total > disponible then
                  IO.pure(
                    Left(
                      DomainError.Business(
                        s"Crédito insuficiente para ${ov.folio}: disponible=$disponible, total=${ov.total}"
                      )
                    )
                  )
                else
                  detalles.traverse(d => s.option(selectStockForUpdate)((d.productoId.value, ov.almacenId.value))).flatMap {
                    stocks =>
                      val errores = detalles.zip(stocks).flatMap { case (d, stockOpt) =>
                        stockOpt match
                          case None =>
                            Some(s"Sin stock del producto ${d.productoId.value} en el almacén")
                          case Some(stock) =>
                            val disponibleStock = stock.cantidad - stock.reservado
                            if disponibleStock < d.cantidad then
                              Some(
                                s"Stock insuficiente del producto ${d.productoId.value}: disponible=$disponibleStock, solicitado=${d.cantidad}"
                              )
                            else None
                      }
                      if errores.nonEmpty then
                        IO.pure(Left(DomainError.Business(errores.mkString("; "))))
                      else
                        for
                          _ <- detalles.traverse(d =>
                            s.execute(reservarStock)((d.cantidad, d.productoId.value, ov.almacenId.value))
                          )
                          _ <- s.execute(updateEstadoOrden)(("CONFIRMADA", ov.id.value))
                        yield Right(ov.copy(estado = EstadoOrdenVenta.Confirmada, detalles = detalles))
                  }
          yield result
      }
    }

  def facturarOrden(id: OrdenVentaId): IO[Either[DomainError, Factura]] =
    db.transaction { s =>
      s.option(selectOrden)(id.value).flatMap {
        case None => IO.pure(Left(DomainError.NotFound("Orden de venta", id.value.toString)))
        case Some(ov) if ov.estado != EstadoOrdenVenta.Confirmada =>
          IO.pure(Left(DomainError.Conflict(s"La OV ${ov.folio} no está confirmada")))
        case Some(ov) =>
          for
            detalles <- s.execute(selectDetallesOV)(ov.id.value)
            stocks <- detalles.traverse(d => s.option(selectStockForUpdate)((d.productoId.value, ov.almacenId.value)))
            errores = detalles.zip(stocks).flatMap { case (d, stockOpt) =>
              stockOpt match
                case None => Some(s"Sin stock del producto ${d.productoId.value} en el almacén")
                case Some(stock) =>
                  if stock.cantidad < d.cantidad || stock.reservado < d.cantidad then
                    Some(s"Stock reservado insuficiente para el producto ${d.productoId.value}")
                  else None
            }
            result <-
              if errores.nonEmpty then IO.pure(Left(DomainError.Business(errores.mkString("; "))))
              else
                for
                  _ <- detalles.traverse(d =>
                    s.execute(descontarStock)(
                      (d.cantidad, d.cantidad, d.productoId.value, ov.almacenId.value, d.cantidad, d.cantidad)
                    )
                  )
                  _ <- detalles.traverse(d =>
                    s.execute(insertMovimientoSalida)(
                      (d.productoId.value, ov.almacenId.value, d.cantidad, ov.folio)
                    )
                  )
                  factura <- s.unique(insertFactura)(
                    (ov.id.value, ov.clienteId.value, ov.subtotal, ov.impuestos, ov.total)
                  )
                  _ <- s.unique(insertCuenta)(
                    (
                      factura.id.value,
                      ov.clienteId.value,
                      factura.total,
                      factura.total,
                      Some(LocalDate.now().plusDays(30))
                    )
                  )
                  _ <- s.execute(sumarSaldoCliente)((factura.total, ov.clienteId.value))
                  _ <- AsientoWriter.registrar(
                    s,
                    "VENTA",
                    factura.folio,
                    s"Factura ${factura.folio}",
                    List(
                      AsientoWriter.Linea("1201", factura.total, BigDecimal(0), Some("Cuentas por cobrar")),
                      AsientoWriter.Linea("4101", BigDecimal(0), factura.subtotal, Some("Ingresos por ventas")),
                      AsientoWriter.Linea("2102", BigDecimal(0), factura.impuestos, Some("IVA por pagar"))
                    )
                  )
                  _ <- s.execute(updateEstadoOrden)(("FACTURADA", ov.id.value))
                yield Right(factura)
          yield result
      }
    }

  def listFacturas(page: Int, size: Int): IO[Page[Factura]] =
    pageOf(selectFacturasPage, countFacturas, page, size)

  def listCuentasPorCobrar(page: Int, size: Int): IO[Page[CuentaPorCobrar]] =
    pageOf(selectCuentasPage, countCuentas, page, size)

  def registrarPago(cuentaId: CuentaCobrarId, input: PagoInput): IO[Either[DomainError, Pago]] =
    db.transaction { s =>
      s.option(selectCuentaById)(cuentaId.value).flatMap {
        case None => IO.pure(Left(DomainError.NotFound("Cuenta por cobrar", cuentaId.value.toString)))
        case Some(cuenta) if cuenta.estado != EstadoCuentaCobrar.Pendiente =>
          IO.pure(Left(DomainError.Conflict(s"La cuenta no está pendiente (estado=${cuenta.estado})")))
        case Some(cuenta) if input.monto > cuenta.saldo =>
          IO.pure(
            Left(
              DomainError.Business(s"El pago excede el saldo: saldo=${cuenta.saldo}, monto=${input.monto}")
            )
          )
        case Some(cuenta) =>
          val nuevoSaldo = cuenta.saldo - input.monto
          val nuevoEstado = if nuevoSaldo <= 0 then "PAGADA" else "PENDIENTE"
          for
            pago <- s.unique(insertPago)((cuenta.id.value, input.monto, input.medio, input.referencia))
            _ <- s.execute(updateCuenta)((nuevoSaldo, nuevoEstado, cuenta.id.value))
            _ <- s.execute(restarSaldoCliente)((input.monto, cuenta.clienteId.value))
            _ <- AsientoWriter.registrar(
              s,
              "PAGO",
              s"PAGO-${pago.id}",
              s"Pago de cuenta por cobrar ${cuenta.id.value}",
              List(
                AsientoWriter.Linea("1102", input.monto, BigDecimal(0), Some("Bancos")),
                AsientoWriter.Linea("1201", BigDecimal(0), input.monto, Some("Cuentas por cobrar"))
              )
            )
          yield Right(pago)
      }
    }

  private def pageOf[A](
      select: Query[(Int, Int), A],
      count: Query[Void, Long],
      page: Int,
      size: Int
  ): IO[Page[A]] =
    db.use { s =>
      val safePage = math.max(page, 0)
      val safeSize = math.max(1, math.min(size, 100))
      for
        items <- s.execute(select)((safeSize, safePage * safeSize))
        total <- s.unique(count)
      yield Page(items, safePage, safeSize, total)
    }
