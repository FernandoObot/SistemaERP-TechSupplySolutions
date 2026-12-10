package erp.adapters.http

import cats.effect.IO
import erp.application.contabilidad.ContabilidadService
import erp.domain.{AsientoId, DomainError}
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.time.{Instant, LocalDate, ZoneOffset}
import java.util.UUID
import scala.util.Try

final class ContabilidadEndpoints(service: ContabilidadService[IO]):

  private val base = endpoint.in("api" / "v1").errorOut(ApiErrors.output)

  private def parseUuid(value: String): Option[AsientoId] =
    Try(UUID.fromString(value)).toOption.map(AsientoId(_))

  private def toFailure(e: DomainError): ApiErrors.Failure =
    e match
      case DomainError.NotFound(_, _)      => ApiErrors.notFound(e.message)
      case DomainError.Validation(details) => ApiErrors.validation(details)
      case DomainError.Business(message)   => ApiErrors.business(message)
      case DomainError.Conflict(message)   => ApiErrors.conflict(message)

  private def optInstant(
      value: Option[String],
      field: String,
      default: Instant,
      finDeDia: Boolean = false
  ): Either[ApiErrors.Failure, Instant] =
    value.map(_.trim).filter(_.nonEmpty) match
      case None => Right(default)
      case Some(v) =>
        Try(Instant.parse(v)).toOption match
          case Some(instant) => Right(instant)
          case None =>
            Try(LocalDate.parse(v)).toEither.left
              .map(_ => ApiErrors.validation(List(s"$field: fecha inválida ($v), use ISO-8601")))
              .map { fecha =>
                val inicio = fecha.atStartOfDay(ZoneOffset.UTC).toInstant
                if finDeDia then inicio.plusSeconds(24 * 60 * 60) else inicio
              }

  private def rango(
      desde: Option[String],
      hasta: Option[String]
  ): Either[ApiErrors.Failure, (Instant, Instant)] =
    val inicioMes = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant
    for
      d <- optInstant(desde, "desde", inicioMes)
      h <- optInstant(hasta, "hasta", Instant.now(), finDeDia = true)
    yield (d, h)

  // ---------------------------------------------------------------------------
  // Asientos
  // ---------------------------------------------------------------------------

  private val asientos = base.in("asientos")

  val listAsientos: ServerEndpoint[Any, IO] =
    asientos.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(50))
      .out(jsonBody[PageDto[AsientoDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.listAsientos(page, size).map(p => PageDto.from(p.map(AsientoDto.from)))
      }

  val findAsiento: ServerEndpoint[Any, IO] =
    asientos.get
      .in(path[String]("id"))
      .out(jsonBody[AsientoDto])
      .serverLogic[IO] { id =>
        parseUuid(id) match
          case None => IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(aid) =>
            service.findAsiento(aid).map {
              case Some(a) => Right(AsientoDto.from(a))
              case None    => Left(ApiErrors.notFound(s"Asiento $id no existe"))
            }
      }

  val createAsiento: ServerEndpoint[Any, IO] =
    asientos.post
      .in(jsonBody[AsientoInputDto])
      .out(jsonBody[AsientoDto])
      .serverLogic[IO] { input =>
        input.toDomain match
          case Left(error) => IO.pure(Left(ApiErrors.validation(List(error))))
          case Right(domain) =>
            service.crearAsiento(domain).map {
              case Right(a)  => Right(AsientoDto.from(a))
              case Left(err) => Left(toFailure(err))
            }
      }

  // ---------------------------------------------------------------------------
  // Reportes
  // ---------------------------------------------------------------------------

  private val contabilidad = base.in("contabilidad")

  val balancePrueba: ServerEndpoint[Any, IO] =
    contabilidad.get
      .in("balance-prueba")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .out(jsonBody[List[BalanceRowDto]])
      .serverLogic[IO] { (desde, hasta) =>
        rango(desde, hasta) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h)) =>
            service.balancePrueba(d, h).map(rows => Right(rows.map(BalanceRowDto.from)))
      }

  val estadoResultados: ServerEndpoint[Any, IO] =
    contabilidad.get
      .in("estado-resultados")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .out(jsonBody[EstadoResultadosDto])
      .serverLogic[IO] { (desde, hasta) =>
        rango(desde, hasta) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h)) =>
            service.estadoResultados(d, h).map(e => Right(EstadoResultadosDto.from(e)))
      }

  val balanceGeneral: ServerEndpoint[Any, IO] =
    contabilidad.get
      .in("balance-general")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .out(jsonBody[BalanceGeneralDto])
      .serverLogic[IO] { (desde, hasta) =>
        rango(desde, hasta) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h)) =>
            service.balanceGeneral(d, h).map(b => Right(BalanceGeneralDto.from(b)))
      }

  val all: List[ServerEndpoint[Any, IO]] =
    List(listAsientos, findAsiento, createAsiento, balancePrueba, estadoResultados, balanceGeneral)
