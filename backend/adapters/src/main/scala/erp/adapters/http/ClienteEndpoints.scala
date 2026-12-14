package erp.adapters.http

import cats.data.Validated
import cats.effect.IO
import cats.syntax.all.*
import erp.application.maestra.ClienteService
import erp.application.validation.{ClienteValidator, ValidationError}
import erp.domain.ClienteId
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.util.UUID

final class ClienteEndpoints(service: ClienteService[IO]):

  private val base = endpoint.in("api" / "v1" / "clientes").errorOut(ApiErrors.output)

  private def parseId(value: String): Option[ClienteId] =
    scala.util.Try(UUID.fromString(value)).toOption.map(ClienteId(_))

  private def invalid(errors: List[ValidationError]): ApiErrors.Failure =
    ApiErrors.validation(errors.map(e => s"${e.field}: ${e.message}"))

  val list: ServerEndpoint[Any, IO] =
    base.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(20))
      .out(jsonBody[PageDto[ClienteDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.list(page, size).map(p => PageDto.from(p.map(ClienteDto.from)))
      }

  val create: ServerEndpoint[Any, IO] =
    base.post
      .in(jsonBody[ClienteInputDto])
      .out(jsonBody[ClienteDto])
      .serverLogic[IO] { input =>
        ClienteValidator.validate(input.toDomain) match
          case Validated.Valid(valid) => service.create(valid).map(c => Right(ClienteDto.from(c)))
          case Validated.Invalid(errs) => IO.pure(Left(invalid(errs.toList)))
      }

  val find: ServerEndpoint[Any, IO] =
    base.get
      .in(path[String]("id"))
      .out(jsonBody[ClienteDto])
      .serverLogic[IO] { id =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(cid) =>
            service.find(cid).map {
              case Some(c) => Right(ClienteDto.from(c))
              case None    => Left(ApiErrors.notFound(s"Cliente $id no existe"))
            }
      }

  val update: ServerEndpoint[Any, IO] =
    base.put
      .in(path[String]("id"))
      .in(jsonBody[ClienteInputDto])
      .out(jsonBody[ClienteDto])
      .serverLogic[IO] { case (id, input) =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(cid) =>
            ClienteValidator.validate(input.toDomain) match
              case Validated.Invalid(errs) => IO.pure(Left(invalid(errs.toList)))
              case Validated.Valid(valid) =>
                service.update(cid, valid).map {
                  case Some(c) => Right(ClienteDto.from(c))
                  case None    => Left(ApiErrors.notFound(s"Cliente $id no existe"))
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
              case false => Left(ApiErrors.notFound(s"Cliente $id no existe"))
            }
      }

  val all: List[ServerEndpoint[Any, IO]] = List(list, create, find, update, delete)
