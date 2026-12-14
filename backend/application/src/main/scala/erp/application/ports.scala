package erp.application

import erp.domain.*
import erp.domain.compras.*
import erp.domain.contabilidad.*
import erp.domain.inventario.*
import erp.domain.maestra.{Almacen, Cliente, Empleado, Producto, Proveedor}
import erp.domain.reporteria.*
import erp.domain.seguridad.*
import erp.domain.rrhh.*
import erp.domain.ventas.*

import java.time.Instant
import java.util.UUID

final case class Page[A](items: List[A], page: Int, size: Int, total: Long):
  def totalPages: Int =
    if size <= 0 then 0 else ((total + size - 1) / size).toInt

  def map[B](f: A => B): Page[B] =
    Page(items.map(f), page, size, total)

/** Puerto genérico de persistencia para catálogos (C-07). */
trait CrudRepository[F[_], A, Id]:
  def create(a: A): F[A]
  def find(id: Id): F[Option[A]]
  def update(id: Id, a: A): F[Option[A]]
  def softDelete(id: Id): F[Boolean]
  def list(page: Int, size: Int): F[Page[A]]

/** Puerto de compras (Sprint 2). */
trait ComprasRepository[F[_]]:
  def createOrden(input: OrdenCompraInput): F[Either[DomainError, OrdenCompra]]
  def findOrden(id: OrdenCompraId): F[Option[OrdenCompra]]
  def listOrdenes(page: Int, size: Int): F[Page[OrdenCompra]]
  def recibir(id: OrdenCompraId, input: RecepcionInput): F[Either[DomainError, Recepcion]]
  def listRecepciones(id: OrdenCompraId): F[List[Recepcion]]

/** Puerto de inventario (Sprint 3). */
trait InventarioRepository[F[_]]:
  def registrarMovimiento(
      input: MovimientoInput,
      usuario: Option[String]
  ): F[Either[DomainError, Movimiento]]
  def listMovimientos(
      productoId: Option[ProductoId],
      almacenId: Option[AlmacenId],
      tipo: Option[TipoMovimiento],
      page: Int,
      size: Int
  ): F[Page[Movimiento]]
  def listStock(
      q: Option[String],
      productoId: Option[ProductoId],
      almacenId: Option[AlmacenId],
      page: Int,
      size: Int
  ): F[Page[StockItem]]
  def listAlertas(pendientes: Boolean, page: Int, size: Int): F[Page[Alerta]]
  def atenderAlerta(id: UUID): F[Boolean]
  def registrarConteo(input: ConteoInput, usuario: Option[String]): F[Either[DomainError, Conteo]]
  def reporteRotacion(
      desde: Instant,
      hasta: Instant,
      almacenId: Option[AlmacenId]
  ): F[List[RotacionItem]]

/** Puerto de ventas (Sprint 5). */
trait VentasRepository[F[_]]:
  def createCotizacion(input: CotizacionInput): F[Either[DomainError, Cotizacion]]
  def findCotizacion(id: CotizacionId): F[Option[Cotizacion]]
  def listCotizaciones(page: Int, size: Int): F[Page[Cotizacion]]
  def convertirCotizacion(id: CotizacionId, almacenId: AlmacenId): F[Either[DomainError, OrdenVenta]]
  def findOrdenVenta(id: OrdenVentaId): F[Option[OrdenVenta]]
  def listOrdenesVenta(page: Int, size: Int): F[Page[OrdenVenta]]
  def confirmarOrden(id: OrdenVentaId): F[Either[DomainError, OrdenVenta]]
  def facturarOrden(id: OrdenVentaId): F[Either[DomainError, Factura]]
  def listFacturas(page: Int, size: Int): F[Page[Factura]]
  def listCuentasPorCobrar(page: Int, size: Int): F[Page[CuentaPorCobrar]]
  def registrarPago(cuentaId: CuentaCobrarId, input: PagoInput): F[Either[DomainError, Pago]]

/** Puerto de contabilidad (Sprint 7). */
trait ContabilidadRepository[F[_]]:
  def listAsientos(page: Int, size: Int): F[Page[Asiento]]
  def findAsiento(id: AsientoId): F[Option[Asiento]]
  def crearAsiento(input: AsientoInput): F[Either[DomainError, Asiento]]
  def balancePrueba(desde: Instant, hasta: Instant): F[List[BalanceRow]]

/** Puerto de reportería (Sprint 9). */
trait ReporteriaRepository[F[_]]:
  def dashboard: F[DashboardResumen]
  def ventasPorCliente(desde: Instant, hasta: Instant): F[List[VentasPorCliente]]
  def ventasPorLinea(desde: Instant, hasta: Instant): F[List[VentasPorLinea]]
  def topProductos(desde: Instant, hasta: Instant): F[List[TopProducto]]
  def cartera: F[List[CarteraItem]]

/** Puerto de RRHH (Sprint 9). */
trait RrhhRepository[F[_]]:
  def listNominas(page: Int, size: Int): F[Page[Nomina]]
  def findNomina(id: NominaId): F[Option[Nomina]]
  def generarNomina(periodo: String): F[Either[DomainError, Nomina]]
  def costoPorDepartamento: F[List[CostoDepartamento]]

/** Puerto del catálogo de roles (RF-SEG-04). */
trait RolRepository[F[_]]:
  def listar: F[List[Rol]]
  def crear(input: RolInput): F[Either[DomainError, Rol]]

/** Puerto de administración de usuarios (Supabase Auth Admin). */
trait UserAdminPort[F[_]]:
  def listar: F[List[erp.application.seguridad.UsuarioCuenta]]
  def crear(
      input: erp.application.seguridad.CrearUsuarioInput
  ): F[Either[String, erp.application.seguridad.UsuarioCuenta]]
  def actualizarRol(
      id: String,
      role: String
  ): F[Either[String, erp.application.seguridad.UsuarioCuenta]]
  def eliminar(id: String): F[Either[String, Unit]]

/** Puerto de autenticación/autorización (C-01). */
trait AuthPort[F[_]]:
  def currentUser: F[Option[String]]
  def requireRole(role: String): F[Unit]

/** Puerto de auditoría (C-04). */
trait AuditPort[F[_]]:
  def record(actor: String, entity: String, entityId: String, action: String): F[Unit]

/** Puerto de búsqueda avanzada (C-02). */
trait SearchPort[F[_], A]:
  def search(q: Option[String], page: Int, size: Int, sort: Option[String]): F[Page[A]]

/** Puerto de notificaciones (C-05). */
trait NotificationPort[F[_]]:
  def notify(recipient: String, template: String, data: Map[String, String]): F[Unit]

/** Puerto de reportería (C-03). */
trait ReportPort[F[_]]:
  def generate(reportId: String, params: Map[String, String], format: String): F[String]

type ProductoRepository[F[_]]  = CrudRepository[F, Producto, ProductoId]
type ProveedorRepository[F[_]] = CrudRepository[F, Proveedor, ProveedorId]
type AlmacenRepository[F[_]]   = CrudRepository[F, Almacen, AlmacenId]
type ClienteRepository[F[_]]   = CrudRepository[F, Cliente, ClienteId]
type PlanCuentaRepository[F[_]] = CrudRepository[F, PlanCuenta, CuentaContableId]
type EmpleadoRepository[F[_]] = CrudRepository[F, Empleado, EmpleadoId]
