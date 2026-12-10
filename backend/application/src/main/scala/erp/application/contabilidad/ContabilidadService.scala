package erp.application.contabilidad

import cats.Applicative
import cats.data.Validated
import cats.syntax.all.*
import erp.application.{ContabilidadRepository, Page}
import erp.application.validation.{AsientoValidator, ValidationError}
import erp.domain.{AsientoId, DomainError}
import erp.domain.contabilidad.*

import java.time.Instant

final class ContabilidadService[F[_]: Applicative](repo: ContabilidadRepository[F]):

  def listAsientos(page: Int, size: Int): F[Page[Asiento]] =
    repo.listAsientos(page, size)

  def findAsiento(id: AsientoId): F[Option[Asiento]] =
    repo.findAsiento(id)

  def crearAsiento(input: AsientoInput): F[Either[DomainError, Asiento]] =
    AsientoValidator.validar(input) match
      case Validated.Valid(_)        => repo.crearAsiento(input)
      case Validated.Invalid(errors) => Applicative[F].pure(Left(invalid(errors.toList)))

  def balancePrueba(desde: Instant, hasta: Instant): F[List[BalanceRow]] =
    repo.balancePrueba(desde, hasta)

  def estadoResultados(desde: Instant, hasta: Instant): F[EstadoResultados] =
    repo.balancePrueba(desde, hasta).map(Contabilidad.estadoResultados)

  def balanceGeneral(desde: Instant, hasta: Instant): F[BalanceGeneral] =
    repo.balancePrueba(desde, hasta).map(Contabilidad.balanceGeneral)

  private def invalid(errors: List[ValidationError]): DomainError =
    DomainError.Validation(errors.map(e => s"${e.field}: ${e.message}"))
