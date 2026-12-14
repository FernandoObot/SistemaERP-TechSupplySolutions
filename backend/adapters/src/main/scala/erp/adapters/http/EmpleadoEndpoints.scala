package erp.adapters.http

import cats.data.Validated
import cats.effect.IO
import cats.syntax.all.*
import erp.application.maestra.EmpleadoService
import erp.application.validation.{EmpleadoValidator, ValidationError}
import erp.domain.EmpleadoId
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.util.UUID

final class EmpleadoEndpoints(service: EmpleadoService[IO]):

  private val base = endpoint.in("api" / "v1" / "empleados").errorOut(ApiErrors.output)

  private def parseId(value: String): Option[EmpleadoId] =
    scala.util.Try(UUID.fromString(value)).toOption.map(EmpleadoId(_))

  private def invalid(errors: List[ValidationError]): ApiErrors.Failure =
    ApiErrors.validation(errors.map(e => s"${e.field}: ${e.message}"))

  val list: ServerEndpoint[Any, IO] =
    base.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(100))
      .out(jsonBody[PageDto[EmpleadoDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.list(page, size).map(p => PageDto.from(p.map(EmpleadoDto.from)))
      }

  val create: ServerEndpoint[Any, IO] =
    base.post
      .in(jsonBody[EmpleadoInputDto])
      .out(jsonBody[EmpleadoDto])
      .serverLogic[IO] { input =>
        EmpleadoValidator.validate(input.toDomain) match
          case Validated.Valid(valid)  => service.create(valid).map(e => Right(EmpleadoDto.from(e)))
          case Validated.Invalid(errs) => IO.pure(Left(invalid(errs.toList)))
      }

  val find: ServerEndpoint[Any, IO] =
    base.get
      .in(path[String]("id"))
      .out(jsonBody[EmpleadoDto])
      .serverLogic[IO] { id =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(eid) =>
            service.find(eid).map {
              case Some(e) => Right(EmpleadoDto.from(e))
              case None    => Left(ApiErrors.notFound(s"Empleado $id no existe"))
            }
      }

  val update: ServerEndpoint[Any, IO] =
    base.put
      .in(path[String]("id"))
      .in(jsonBody[EmpleadoInputDto])
      .out(jsonBody[EmpleadoDto])
      .serverLogic[IO] { case (id, input) =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(eid) =>
            EmpleadoValidator.validate(input.toDomain) match
              case Validated.Invalid(errs) => IO.pure(Left(invalid(errs.toList)))
              case Validated.Valid(valid) =>
                service.update(eid, valid).map {
                  case Some(e) => Right(EmpleadoDto.from(e))
                  case None    => Left(ApiErrors.notFound(s"Empleado $id no existe"))
                }
      }

  val delete: ServerEndpoint[Any, IO] =
    base.delete
      .in(path[String]("id"))
      .out(statusCode(StatusCode.NoContent))
      .serverLogic[IO] { id =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(eid) =>
            service.delete(eid).map {
              case true  => Right(())
              case false => Left(ApiErrors.notFound(s"Empleado $id no existe"))
            }
      }

  val all: List[ServerEndpoint[Any, IO]] = List(list, create, find, update, delete)
