package erp.domain.ventas

import erp.domain.{AlmacenId, ClienteId, CotizacionId, CuentaCobrarId, FacturaId, OrdenVentaId, ProductoId}

import java.time.{Instant, LocalDate}
import java.util.UUID

enum EstadoCotizacion:
  case Borrador, Enviada, Aprobada, Rechazada, Vencida, Convertida

enum EstadoOrdenVenta:
  case Borrador, Confirmada, Facturada, Entregada, Cancelada

enum EstadoFactura:
  case Emitida, Pagada, Cancelada

enum EstadoCuentaCobrar:
  case Pendiente, Pagada, Anulada

final case class DetalleVentaInput(
    productoId: ProductoId,
    cantidad: Int,
    precioUnitario: BigDecimal,
    descuento: BigDecimal
)

final case class CotizacionInput(
    clienteId: ClienteId,
    vigencia: LocalDate,
    observaciones: Option[String],
    detalles: List[DetalleVentaInput]
)

final case class DetalleVenta(
    id: UUID,
    productoId: ProductoId,
    cantidad: Int,
    precioUnitario: BigDecimal,
    descuento: BigDecimal,
    subtotal: BigDecimal
)

final case class Totales(subtotal: BigDecimal, impuestos: BigDecimal, total: BigDecimal)

final case class Cotizacion(
    id: CotizacionId,
    folio: String,
    clienteId: ClienteId,
    fecha: Instant,
    vigencia: LocalDate,
    estado: EstadoCotizacion,
    subtotal: BigDecimal,
    impuestos: BigDecimal,
    total: BigDecimal,
    observaciones: Option[String],
    version: Int,
    createdAt: Instant,
    updatedAt: Instant,
    detalles: List[DetalleVenta]
)

final case class OrdenVentaInput(
    clienteId: ClienteId,
    almacenId: AlmacenId,
    observaciones: Option[String],
    detalles: List[DetalleVentaInput]
)

final case class OrdenVenta(
    id: OrdenVentaId,
    folio: String,
    clienteId: ClienteId,
    cotizacionId: Option[CotizacionId],
    almacenId: AlmacenId,
    fecha: Instant,
    estado: EstadoOrdenVenta,
    subtotal: BigDecimal,
    impuestos: BigDecimal,
    total: BigDecimal,
    observaciones: Option[String],
    version: Int,
    createdAt: Instant,
    updatedAt: Instant,
    detalles: List[DetalleVenta]
)

final case class Factura(
    id: FacturaId,
    folio: String,
    ordenVentaId: OrdenVentaId,
    clienteId: ClienteId,
    fecha: Instant,
    subtotal: BigDecimal,
    impuestos: BigDecimal,
    total: BigDecimal,
    estado: EstadoFactura,
    version: Int,
    createdAt: Instant,
    updatedAt: Instant
)

final case class CuentaPorCobrar(
    id: CuentaCobrarId,
    facturaId: FacturaId,
    clienteId: ClienteId,
    monto: BigDecimal,
    saldo: BigDecimal,
    estado: EstadoCuentaCobrar,
    fechaVencimiento: Option[LocalDate],
    createdAt: Instant,
    updatedAt: Instant
)

final case class PagoInput(
    monto: BigDecimal,
    medio: String,
    referencia: Option[String]
)

final case class Pago(
    id: UUID,
    cuentaId: CuentaCobrarId,
    monto: BigDecimal,
    fecha: Instant,
    medio: String,
    referencia: Option[String]
)

object Ventas:
  val TasaImpuesto: BigDecimal = BigDecimal("0.16")

  def redondear(value: BigDecimal): BigDecimal =
    value.setScale(2, BigDecimal.RoundingMode.HALF_UP)

  def subtotalLinea(cantidad: Int, precioUnitario: BigDecimal, descuento: BigDecimal): BigDecimal =
    redondear(BigDecimal(cantidad) * precioUnitario - descuento)

  def calcular(detalles: List[DetalleVentaInput], tasa: BigDecimal = TasaImpuesto): Totales =
    val subtotal = redondear(
      detalles.map(d => BigDecimal(d.cantidad) * d.precioUnitario - d.descuento).sum
    )
    val impuestos = redondear(subtotal * tasa)
    Totales(subtotal, impuestos, redondear(subtotal + impuestos))

  def creditoDisponible(
      limiteCredito: BigDecimal,
      saldo: BigDecimal,
      comprometido: BigDecimal
  ): BigDecimal =
    limiteCredito - saldo - comprometido

  def vigente(vigencia: LocalDate, hoy: LocalDate = LocalDate.now()): Boolean =
    !vigencia.isBefore(hoy)
