package erp.domain

import java.util.UUID

final case class ProductoId(value: UUID)
object ProductoId:
  def random(): ProductoId = ProductoId(UUID.randomUUID())

final case class ProveedorId(value: UUID)
object ProveedorId:
  def random(): ProveedorId = ProveedorId(UUID.randomUUID())

final case class ClienteId(value: UUID)
object ClienteId:
  def random(): ClienteId = ClienteId(UUID.randomUUID())

final case class EmpleadoId(value: UUID)
object EmpleadoId:
  def random(): EmpleadoId = EmpleadoId(UUID.randomUUID())

final case class AlmacenId(value: UUID)
object AlmacenId:
  def random(): AlmacenId = AlmacenId(UUID.randomUUID())

final case class OrdenCompraId(value: UUID)
object OrdenCompraId:
  def random(): OrdenCompraId = OrdenCompraId(UUID.randomUUID())

final case class RecepcionId(value: UUID)
object RecepcionId:
  def random(): RecepcionId = RecepcionId(UUID.randomUUID())

final case class CotizacionId(value: UUID)
object CotizacionId:
  def random(): CotizacionId = CotizacionId(UUID.randomUUID())

final case class OrdenVentaId(value: UUID)
object OrdenVentaId:
  def random(): OrdenVentaId = OrdenVentaId(UUID.randomUUID())

final case class FacturaId(value: UUID)
object FacturaId:
  def random(): FacturaId = FacturaId(UUID.randomUUID())

final case class CuentaCobrarId(value: UUID)
object CuentaCobrarId:
  def random(): CuentaCobrarId = CuentaCobrarId(UUID.randomUUID())

final case class PagoId(value: UUID)
object PagoId:
  def random(): PagoId = PagoId(UUID.randomUUID())

final case class CuentaContableId(value: UUID)
object CuentaContableId:
  def random(): CuentaContableId = CuentaContableId(UUID.randomUUID())

final case class AsientoId(value: UUID)
object AsientoId:
  def random(): AsientoId = AsientoId(UUID.randomUUID())

final case class NominaId(value: UUID)
object NominaId:
  def random(): NominaId = NominaId(UUID.randomUUID())
