package erp.application.rrhh

import cats.Applicative
import cats.data.Validated
import cats.syntax.all.*
import erp.application.{Page, RrhhRepository}
import erp.application.validation.{NominaValidator, ValidationError}
import erp.domain.{DomainError, NominaId}
import erp.domain.rrhh.*

final class RrhhService[F[_]: Applicative](repo: RrhhRepository[F]):

  def listNominas(page: Int, size: Int): F[Page[Nomina]] =
    repo.listNominas(page, size)

  def findNomina(id: NominaId): F[Option[Nomina]] =
    repo.findNomina(id)

  def generarNomina(input: NominaInput): F[Either[DomainError, Nomina]] =
    NominaValidator.validar(input) match
      case Validated.Valid(_)        => repo.generarNomina(input.periodo.trim)
      case Validated.Invalid(errors) => Applicative[F].pure(Left(invalid(errors.toList)))

  def costoPorDepartamento: F[List[CostoDepartamento]] =
    repo.costoPorDepartamento

  private def invalid(errors: List[ValidationError]): DomainError =
    DomainError.Validation(errors.map(e => s"${e.field}: ${e.message}"))
