package erp.application.ventas

import cats.Applicative
import cats.data.Validated
import cats.syntax.all.*
import erp.application.{Page, VentasRepository}
import erp.application.validation.{ValidationError, VentasValidator}
import erp.domain.{AlmacenId, CotizacionId, CuentaCobrarId, DomainError, OrdenVentaId}
import erp.domain.ventas.*

final class VentasService[F[_]: Applicative](repo: VentasRepository[F]):

  def createCotizacion(input: CotizacionInput): F[Either[DomainError, Cotizacion]] =
    VentasValidator.validarCotizacion(input) match
      case Validated.Valid(_)        => repo.createCotizacion(input)
      case Validated.Invalid(errors) => Applicative[F].pure(Left(invalid(errors.toList)))

  def findCotizacion(id: CotizacionId): F[Option[Cotizacion]] =
    repo.findCotizacion(id)

  def listCotizaciones(page: Int, size: Int): F[Page[Cotizacion]] =
    repo.listCotizaciones(page, size)

  def convertirCotizacion(id: CotizacionId, almacenId: AlmacenId): F[Either[DomainError, OrdenVenta]] =
    repo.convertirCotizacion(id, almacenId)

  def findOrdenVenta(id: OrdenVentaId): F[Option[OrdenVenta]] =
    repo.findOrdenVenta(id)

  def listOrdenesVenta(page: Int, size: Int): F[Page[OrdenVenta]] =
    repo.listOrdenesVenta(page, size)

  def confirmarOrden(id: OrdenVentaId): F[Either[DomainError, OrdenVenta]] =
    repo.confirmarOrden(id)

  def facturarOrden(id: OrdenVentaId): F[Either[DomainError, Factura]] =
    repo.facturarOrden(id)

  def listFacturas(page: Int, size: Int): F[Page[Factura]] =
    repo.listFacturas(page, size)

  def listCuentasPorCobrar(page: Int, size: Int): F[Page[CuentaPorCobrar]] =
    repo.listCuentasPorCobrar(page, size)

  def registrarPago(cuentaId: CuentaCobrarId, input: PagoInput): F[Either[DomainError, Pago]] =
    VentasValidator.validarPago(input) match
      case Validated.Valid(_)        => repo.registrarPago(cuentaId, input)
      case Validated.Invalid(errors) => Applicative[F].pure(Left(invalid(errors.toList)))

  private def invalid(errors: List[ValidationError]): DomainError =
    DomainError.Validation(errors.map(e => s"${e.field}: ${e.message}"))
