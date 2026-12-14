package erp.adapters.http

import cats.effect.IO
import erp.application.reporteria.ReporteriaService
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.time.{Instant, LocalDate, ZoneOffset}
import scala.util.Try

final class ReporteriaEndpoints(service: ReporteriaService[IO]):

  private val base = endpoint.in("api" / "v1" / "reportes").errorOut(ApiErrors.output)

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

  val dashboard: ServerEndpoint[Any, IO] =
    base.get
      .in("dashboard")
      .out(jsonBody[DashboardDto])
      .serverLogicSuccess[IO] { _ =>
        service.dashboard.map(DashboardDto.from)
      }

  val ventasPorCliente: ServerEndpoint[Any, IO] =
    base.get
      .in("ventas-por-cliente")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .out(jsonBody[List[VentasPorClienteDto]])
      .serverLogic[IO] { (desde, hasta) =>
        rango(desde, hasta) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h)) =>
            service.ventasPorCliente(d, h).map(_.map(VentasPorClienteDto.from)).map(Right(_))
      }

  val ventasPorLinea: ServerEndpoint[Any, IO] =
    base.get
      .in("ventas-por-linea")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .out(jsonBody[List[VentasPorLineaDto]])
      .serverLogic[IO] { (desde, hasta) =>
        rango(desde, hasta) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h)) =>
            service.ventasPorLinea(d, h).map(_.map(VentasPorLineaDto.from)).map(Right(_))
      }

  val topProductos: ServerEndpoint[Any, IO] =
    base.get
      .in("top-productos")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .out(jsonBody[List[TopProductoDto]])
      .serverLogic[IO] { (desde, hasta) =>
        rango(desde, hasta) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h)) =>
            service.topProductos(d, h).map(_.map(TopProductoDto.from)).map(Right(_))
      }

  val cartera: ServerEndpoint[Any, IO] =
    base.get
      .in("cartera")
      .out(jsonBody[List[CarteraItemDto]])
      .serverLogicSuccess[IO] { _ =>
        service.cartera.map(_.map(CarteraItemDto.from))
      }

  val all: List[ServerEndpoint[Any, IO]] =
    List(dashboard, ventasPorCliente, ventasPorLinea, topProductos, cartera)
