package erp.application.inventario

import cats.Applicative
import cats.data.Validated
import cats.syntax.all.*
import erp.application.{InventarioRepository, Page}
import erp.application.validation.{InventarioValidator, ValidationError}
import erp.domain.{AlmacenId, DomainError, ProductoId}
import erp.domain.inventario.*

import java.time.Instant
import java.util.UUID

final class InventarioService[F[_]: Applicative](repo: InventarioRepository[F]):

  def registrarMovimiento(input: MovimientoInput): F[Either[DomainError, Movimiento]] =
    InventarioValidator.validarMovimiento(input) match
      case Validated.Valid(_)        => repo.registrarMovimiento(input, None)
      case Validated.Invalid(errors) => Applicative[F].pure(Left(DomainError.Validation(toMessages(errors.toList))))

  def listMovimientos(
      productoId: Option[ProductoId],
      almacenId: Option[AlmacenId],
      tipo: Option[TipoMovimiento],
      page: Int,
      size: Int
  ): F[Page[Movimiento]] =
    repo.listMovimientos(productoId, almacenId, tipo, page, size)

  def listStock(
      q: Option[String],
      productoId: Option[ProductoId],
      almacenId: Option[AlmacenId],
      page: Int,
      size: Int
  ): F[Page[StockItem]] =
    repo.listStock(q, productoId, almacenId, page, size)

  def listAlertas(pendientes: Boolean, page: Int, size: Int): F[Page[Alerta]] =
    repo.listAlertas(pendientes, page, size)

  def atenderAlerta(id: UUID): F[Boolean] =
    repo.atenderAlerta(id)

  def registrarConteo(input: ConteoInput): F[Either[DomainError, Conteo]] =
    InventarioValidator.validarConteo(input) match
      case Validated.Valid(_)        => repo.registrarConteo(input, None)
      case Validated.Invalid(errors) => Applicative[F].pure(Left(DomainError.Validation(toMessages(errors.toList))))

  def reporteRotacion(desde: Instant, hasta: Instant, almacenId: Option[AlmacenId]): F[List[RotacionItem]] =
    repo.reporteRotacion(desde, hasta, almacenId).map(Inventario.clasificarAbc)

  private def toMessages(errors: List[ValidationError]): List[String] =
    errors.map(e => s"${e.field}: ${e.message}")
