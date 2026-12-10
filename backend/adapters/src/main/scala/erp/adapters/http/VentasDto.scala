package erp.adapters.http

import cats.syntax.all.*
import erp.domain.{AlmacenId, ClienteId, ProductoId}
import erp.domain.ventas.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

import java.time.LocalDate
import java.util.UUID
import scala.util.Try

private def parseVentaUuid(value: String): Either[String, UUID] =
  Try(UUID.fromString(value)).toEither.left.map(_ => s"UUID inválido: $value")

private def parseVentaDate(value: String): Either[String, LocalDate] =
  Try(LocalDate.parse(value)).toEither.left.map(_ => s"Fecha inválida (use YYYY-MM-DD): $value")

// ---------------------------------------------------------------------------
// Cotizaciones
// ---------------------------------------------------------------------------

final case class DetalleVentaInputDto(
    productoId: String,
    cantidad: Int,
    precioUnitario: BigDecimal,
    descuento: BigDecimal
)

object DetalleVentaInputDto:
  given Encoder[DetalleVentaInputDto] = deriveEncoder
  given Decoder[DetalleVentaInputDto] = deriveDecoder
  given Schema[DetalleVentaInputDto]  = Schema.derived

final case class CotizacionInputDto(
    clienteId: String,
    vigencia: String,
    observaciones: Option[String],
    detalles: List[DetalleVentaInputDto]
):
  def toDomain: Either[String, CotizacionInput] =
    for
      cliente <- parseVentaUuid(clienteId)
      vigenciaDate <- parseVentaDate(vigencia)
      detallesDomain <- detalles.traverse { d =>
        parseVentaUuid(d.productoId)
          .map(pid => DetalleVentaInput(ProductoId(pid), d.cantidad, d.precioUnitario, d.descuento))
      }
    yield CotizacionInput(
      clienteId = ClienteId(cliente),
      vigencia = vigenciaDate,
      observaciones = observaciones,
      detalles = detallesDomain
    )

object CotizacionInputDto:
  given Encoder[CotizacionInputDto] = deriveEncoder
  given Decoder[CotizacionInputDto] = deriveDecoder
  given Schema[CotizacionInputDto]  = Schema.derived

final case class DetalleVentaDto(
    id: String,
    productoId: String,
    cantidad: Int,
    precioUnitario: BigDecimal,
    descuento: BigDecimal,
    subtotal: BigDecimal
)

object DetalleVentaDto:
  given Encoder[DetalleVentaDto] = deriveEncoder
  given Decoder[DetalleVentaDto] = deriveDecoder
  given Schema[DetalleVentaDto]  = Schema.derived

  def from(d: DetalleVenta): DetalleVentaDto =
    DetalleVentaDto(
      d.id.toString,
      d.productoId.value.toString,
      d.cantidad,
      d.precioUnitario,
      d.descuento,
      d.subtotal
    )

final case class CotizacionDto(
    id: String,
    folio: String,
    clienteId: String,
    fecha: String,
    vigencia: String,
    estado: String,
    subtotal: BigDecimal,
    impuestos: BigDecimal,
    total: BigDecimal,
    observaciones: Option[String],
    version: Int,
    detalles: List[DetalleVentaDto]
)

object CotizacionDto:
  given Encoder[CotizacionDto] = deriveEncoder
  given Decoder[CotizacionDto] = deriveDecoder
  given Schema[CotizacionDto]  = Schema.derived

  def from(c: Cotizacion): CotizacionDto =
    CotizacionDto(
      id = c.id.value.toString,
      folio = c.folio,
      clienteId = c.clienteId.value.toString,
      fecha = c.fecha.toString,
      vigencia = c.vigencia.toString,
      estado = c.estado.toString.toUpperCase,
      subtotal = c.subtotal,
      impuestos = c.impuestos,
      total = c.total,
      observaciones = c.observaciones,
      version = c.version,
      detalles = c.detalles.map(DetalleVentaDto.from)
    )

final case class ConvertirCotizacionInputDto(almacenId: String):
  def toDomain: Either[String, AlmacenId] =
    parseVentaUuid(almacenId).map(AlmacenId(_))

object ConvertirCotizacionInputDto:
  given Encoder[ConvertirCotizacionInputDto] = deriveEncoder
  given Decoder[ConvertirCotizacionInputDto] = deriveDecoder
  given Schema[ConvertirCotizacionInputDto]  = Schema.derived

// ---------------------------------------------------------------------------
// Órdenes de venta
// ---------------------------------------------------------------------------

final case class OrdenVentaDto(
    id: String,
    folio: String,
    clienteId: String,
    cotizacionId: Option[String],
    almacenId: String,
    fecha: String,
    estado: String,
    subtotal: BigDecimal,
    impuestos: BigDecimal,
    total: BigDecimal,
    observaciones: Option[String],
    version: Int,
    detalles: List[DetalleVentaDto]
)

object OrdenVentaDto:
  given Encoder[OrdenVentaDto] = deriveEncoder
  given Decoder[OrdenVentaDto] = deriveDecoder
  given Schema[OrdenVentaDto]  = Schema.derived

  def from(o: OrdenVenta): OrdenVentaDto =
    OrdenVentaDto(
      id = o.id.value.toString,
      folio = o.folio,
      clienteId = o.clienteId.value.toString,
      cotizacionId = o.cotizacionId.map(_.value.toString),
      almacenId = o.almacenId.value.toString,
      fecha = o.fecha.toString,
      estado = o.estado.toString.toUpperCase,
      subtotal = o.subtotal,
      impuestos = o.impuestos,
      total = o.total,
      observaciones = o.observaciones,
      version = o.version,
      detalles = o.detalles.map(DetalleVentaDto.from)
    )

// ---------------------------------------------------------------------------
// Facturas, cuentas por cobrar y pagos
// ---------------------------------------------------------------------------

final case class FacturaDto(
    id: String,
    folio: String,
    ordenVentaId: String,
    clienteId: String,
    fecha: String,
    subtotal: BigDecimal,
    impuestos: BigDecimal,
    total: BigDecimal,
    estado: String,
    version: Int
)

object FacturaDto:
  given Encoder[FacturaDto] = deriveEncoder
  given Decoder[FacturaDto] = deriveDecoder
  given Schema[FacturaDto]  = Schema.derived

  def from(f: Factura): FacturaDto =
    FacturaDto(
      id = f.id.value.toString,
      folio = f.folio,
      ordenVentaId = f.ordenVentaId.value.toString,
      clienteId = f.clienteId.value.toString,
      fecha = f.fecha.toString,
      subtotal = f.subtotal,
      impuestos = f.impuestos,
      total = f.total,
      estado = f.estado.toString.toUpperCase,
      version = f.version
    )

final case class CuentaPorCobrarDto(
    id: String,
    facturaId: String,
    clienteId: String,
    monto: BigDecimal,
    saldo: BigDecimal,
    estado: String,
    fechaVencimiento: Option[String]
)

object CuentaPorCobrarDto:
  given Encoder[CuentaPorCobrarDto] = deriveEncoder
  given Decoder[CuentaPorCobrarDto] = deriveDecoder
  given Schema[CuentaPorCobrarDto]  = Schema.derived

  def from(c: CuentaPorCobrar): CuentaPorCobrarDto =
    CuentaPorCobrarDto(
      id = c.id.value.toString,
      facturaId = c.facturaId.value.toString,
      clienteId = c.clienteId.value.toString,
      monto = c.monto,
      saldo = c.saldo,
      estado = c.estado.toString.toUpperCase,
      fechaVencimiento = c.fechaVencimiento.map(_.toString)
    )

final case class PagoInputDto(
    monto: BigDecimal,
    medio: String,
    referencia: Option[String]
):
  def toDomain: PagoInput = PagoInput(monto, medio, referencia)

object PagoInputDto:
  given Encoder[PagoInputDto] = deriveEncoder
  given Decoder[PagoInputDto] = deriveDecoder
  given Schema[PagoInputDto]  = Schema.derived

final case class PagoDto(
    id: String,
    cuentaId: String,
    monto: BigDecimal,
    fecha: String,
    medio: String,
    referencia: Option[String]
)

object PagoDto:
  given Encoder[PagoDto] = deriveEncoder
  given Decoder[PagoDto] = deriveDecoder
  given Schema[PagoDto]  = Schema.derived

  def from(p: Pago): PagoDto =
    PagoDto(
      id = p.id.toString,
      cuentaId = p.cuentaId.value.toString,
      monto = p.monto,
      fecha = p.fecha.toString,
      medio = p.medio,
      referencia = p.referencia
    )
