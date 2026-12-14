package erp.domain.reporteria

import java.time.LocalDate

final case class DashboardResumen(
    ventasHoy: BigDecimal,
    ventasMes: BigDecimal,
    productosStockBajo: Long,
    ordenesCompraPendientes: Long,
    cuentasPorCobrar: BigDecimal,
    facturasMes: Long
)

final case class VentasPorCliente(
    clienteId: String,
    cliente: String,
    facturas: Long,
    total: BigDecimal
)

final case class VentasPorLinea(
    linea: String,
    cantidad: Long,
    total: BigDecimal
)

final case class TopProducto(
    productoId: String,
    sku: String,
    nombre: String,
    cantidad: Long,
    total: BigDecimal
)

final case class CarteraItem(
    factura: String,
    cliente: String,
    monto: BigDecimal,
    saldo: BigDecimal,
    vencimiento: Option[LocalDate],
    estado: String,
    diasVencido: Long
)
