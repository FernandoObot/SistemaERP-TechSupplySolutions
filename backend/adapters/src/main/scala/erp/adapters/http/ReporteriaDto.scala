package erp.adapters.http

import erp.domain.reporteria.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

final case class DashboardDto(
    ventasHoy: BigDecimal,
    ventasMes: BigDecimal,
    productosStockBajo: Long,
    ordenesCompraPendientes: Long,
    cuentasPorCobrar: BigDecimal,
    facturasMes: Long
)

object DashboardDto:
  given Encoder[DashboardDto] = deriveEncoder
  given Decoder[DashboardDto] = deriveDecoder
  given Schema[DashboardDto]  = Schema.derived

  def from(d: DashboardResumen): DashboardDto =
    DashboardDto(
      d.ventasHoy,
      d.ventasMes,
      d.productosStockBajo,
      d.ordenesCompraPendientes,
      d.cuentasPorCobrar,
      d.facturasMes
    )

final case class VentasPorClienteDto(
    clienteId: String,
    cliente: String,
    facturas: Long,
    total: BigDecimal
)

object VentasPorClienteDto:
  given Encoder[VentasPorClienteDto] = deriveEncoder
  given Decoder[VentasPorClienteDto] = deriveDecoder
  given Schema[VentasPorClienteDto]  = Schema.derived

  def from(v: VentasPorCliente): VentasPorClienteDto =
    VentasPorClienteDto(v.clienteId, v.cliente, v.facturas, v.total)

final case class VentasPorLineaDto(linea: String, cantidad: Long, total: BigDecimal)

object VentasPorLineaDto:
  given Encoder[VentasPorLineaDto] = deriveEncoder
  given Decoder[VentasPorLineaDto] = deriveDecoder
  given Schema[VentasPorLineaDto]  = Schema.derived

  def from(v: VentasPorLinea): VentasPorLineaDto =
    VentasPorLineaDto(v.linea, v.cantidad, v.total)

final case class TopProductoDto(
    productoId: String,
    sku: String,
    nombre: String,
    cantidad: Long,
    total: BigDecimal
)

object TopProductoDto:
  given Encoder[TopProductoDto] = deriveEncoder
  given Decoder[TopProductoDto] = deriveDecoder
  given Schema[TopProductoDto]  = Schema.derived

  def from(t: TopProducto): TopProductoDto =
    TopProductoDto(t.productoId, t.sku, t.nombre, t.cantidad, t.total)

final case class CarteraItemDto(
    factura: String,
    cliente: String,
    monto: BigDecimal,
    saldo: BigDecimal,
    vencimiento: Option[String],
    estado: String,
    diasVencido: Long
)

object CarteraItemDto:
  given Encoder[CarteraItemDto] = deriveEncoder
  given Decoder[CarteraItemDto] = deriveDecoder
  given Schema[CarteraItemDto]  = Schema.derived

  def from(c: CarteraItem): CarteraItemDto =
    CarteraItemDto(
      c.factura,
      c.cliente,
      c.monto,
      c.saldo,
      c.vencimiento.map(_.toString),
      c.estado,
      c.diasVencido
    )
