package erp.adapters.http

import cats.data.Validated
import cats.effect.IO
import cats.syntax.all.*
import erp.application.contabilidad.PlanCuentaService
import erp.application.validation.{PlanCuentaValidator, ValidationError}
import erp.domain.CuentaContableId
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.util.UUID

final class PlanCuentaEndpoints(service: PlanCuentaService[IO]):

  private val base = endpoint.in("api" / "v1" / "plan-cuentas").errorOut(ApiErrors.output)

  private def parseId(value: String): Option[CuentaContableId] =
    scala.util.Try(UUID.fromString(value)).toOption.map(CuentaContableId(_))

  private def invalid(errors: List[ValidationError]): ApiErrors.Failure =
    ApiErrors.validation(errors.map(e => s"${e.field}: ${e.message}"))

  val list: ServerEndpoint[Any, IO] =
    base.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(100))
      .out(jsonBody[PageDto[PlanCuentaDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.list(page, size).map(p => PageDto.from(p.map(PlanCuentaDto.from)))
      }

  val create: ServerEndpoint[Any, IO] =
    base.post
      .in(jsonBody[PlanCuentaInputDto])
      .out(jsonBody[PlanCuentaDto])
      .serverLogic[IO] { input =>
        input.toDomain match
          case Left(error) => IO.pure(Left(ApiErrors.validation(List(error))))
          case Right(domain) =>
            PlanCuentaValidator.validate(domain) match
              case Validated.Invalid(errs) => IO.pure(Left(invalid(errs.toList)))
              case Validated.Valid(valid)  => service.create(valid).map(c => Right(PlanCuentaDto.from(c)))
      }

  val find: ServerEndpoint[Any, IO] =
    base.get
      .in(path[String]("id"))
      .out(jsonBody[PlanCuentaDto])
      .serverLogic[IO] { id =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(cid) =>
            service.find(cid).map {
              case Some(c) => Right(PlanCuentaDto.from(c))
              case None    => Left(ApiErrors.notFound(s"Cuenta $id no existe"))
            }
      }

  val update: ServerEndpoint[Any, IO] =
    base.put
      .in(path[String]("id"))
      .in(jsonBody[PlanCuentaInputDto])
      .out(jsonBody[PlanCuentaDto])
      .serverLogic[IO] { case (id, input) =>
        (parseId(id), input.toDomain) match
          case (None, _)        => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case (_, Left(error)) => IO.pure(Left(ApiErrors.validation(List(error))))
          case (Some(cid), Right(domain)) =>
            PlanCuentaValidator.validate(domain) match
              case Validated.Invalid(errs) => IO.pure(Left(invalid(errs.toList)))
              case Validated.Valid(valid) =>
                service.update(cid, valid).map {
                  case Some(c) => Right(PlanCuentaDto.from(c))
                  case None    => Left(ApiErrors.notFound(s"Cuenta $id no existe"))
                }
      }

  val delete: ServerEndpoint[Any, IO] =
    base.delete
      .in(path[String]("id"))
      .out(statusCode(StatusCode.NoContent))
      .serverLogic[IO] { id =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(cid) =>
            service.delete(cid).map {
              case true  => Right(())
              case false => Left(ApiErrors.notFound(s"Cuenta $id no existe"))
            }
      }

  val all: List[ServerEndpoint[Any, IO]] = List(list, create, find, update, delete)
