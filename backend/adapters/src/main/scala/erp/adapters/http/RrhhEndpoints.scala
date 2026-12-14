package erp.adapters.http

import cats.effect.IO
import erp.application.rrhh.RrhhService
import erp.domain.{DomainError, NominaId}
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.util.UUID
import scala.util.Try

final class RrhhEndpoints(service: RrhhService[IO]):

  private val base = endpoint.in("api" / "v1").errorOut(ApiErrors.output)

  private def parseId(value: String): Option[NominaId] =
    Try(UUID.fromString(value)).toOption.map(NominaId(_))

  private def toFailure(e: DomainError): ApiErrors.Failure =
    e match
      case DomainError.NotFound(_, _)      => ApiErrors.notFound(e.message)
      case DomainError.Validation(details) => ApiErrors.validation(details)
      case DomainError.Business(message)   => ApiErrors.business(message)
      case DomainError.Conflict(message)   => ApiErrors.conflict(message)

  private val nominas = base.in("nominas")

  val listNominas: ServerEndpoint[Any, IO] =
    nominas.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(50))
      .out(jsonBody[PageDto[NominaDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.listNominas(page, size).map(p => PageDto.from(p.map(NominaDto.from)))
      }

  val findNomina: ServerEndpoint[Any, IO] =
    nominas.get
      .in(path[String]("id"))
      .out(jsonBody[NominaDto])
      .serverLogic[IO] { id =>
        parseId(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(nid) =>
            service.findNomina(nid).map {
              case Some(n) => Right(NominaDto.from(n))
              case None    => Left(ApiErrors.notFound(s"Nómina $id no existe"))
            }
      }

  val generarNomina: ServerEndpoint[Any, IO] =
    nominas.post
      .in(jsonBody[NominaInputDto])
      .out(jsonBody[NominaDto])
      .serverLogic[IO] { input =>
        service.generarNomina(input.toDomain).map {
          case Right(n)  => Right(NominaDto.from(n))
          case Left(err) => Left(toFailure(err))
        }
      }

  val costoPorDepartamento: ServerEndpoint[Any, IO] =
    base.in("rrhh" / "costo-por-departamento").get
      .out(jsonBody[List[CostoDepartamentoDto]])
      .serverLogicSuccess[IO] { _ =>
        service.costoPorDepartamento.map(_.map(CostoDepartamentoDto.from))
      }

  val all: List[ServerEndpoint[Any, IO]] =
    List(listNominas, findNomina, generarNomina, costoPorDepartamento)
