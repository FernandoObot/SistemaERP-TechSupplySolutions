package erp.adapters.http

import cats.effect.IO
import erp.application.inventario.InventarioService
import erp.domain.{AlmacenId, DomainError, ProductoId}
import erp.domain.inventario.TipoMovimiento
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.time.{Instant, LocalDate, ZoneOffset}
import java.util.UUID
import scala.util.Try

final class InventarioEndpoints(service: InventarioService[IO]):

  private val base = endpoint.in("api" / "v1" / "inventario").errorOut(ApiErrors.output)

  private def parseId(value: String): Option[UUID] =
    Try(UUID.fromString(value)).toOption

  private def optUuid(
      value: Option[String],
      field: String
  ): Either[ApiErrors.Failure, Option[UUID]] =
    value.map(_.trim).filter(_.nonEmpty) match
      case None    => Right(None)
      case Some(v) => parseId(v).map(Some(_)).toRight(ApiErrors.validation(List(s"$field: UUID inválido ($v)")))

  private def optTipo(
      value: Option[String]
  ): Either[ApiErrors.Failure, Option[TipoMovimiento]] =
    value.map(_.trim).filter(_.nonEmpty) match
      case None => Right(None)
      case Some(v) =>
        TipoMovimiento.values
          .find(_.toString.equalsIgnoreCase(v))
          .map(Some(_))
          .toRight(ApiErrors.validation(List(s"tipo: valor inválido ($v)")))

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

  private def toFailure(e: DomainError): ApiErrors.Failure =
    e match
      case DomainError.NotFound(_, _)      => ApiErrors.notFound(e.message)
      case DomainError.Validation(details) => ApiErrors.validation(details)
      case DomainError.Business(message)   => ApiErrors.business(message)
      case DomainError.Conflict(message)   => ApiErrors.conflict(message)

  val registrarMovimiento: ServerEndpoint[Any, IO] =
    base.post
      .in("movimientos")
      .in(jsonBody[MovimientoInputDto])
      .out(jsonBody[MovimientoDto])
      .serverLogic[IO] { input =>
        input.toDomain match
          case Left(error) => IO.pure(Left(ApiErrors.validation(List(error))))
          case Right(domain) =>
            service.registrarMovimiento(domain).map {
              case Right(mov) => Right(MovimientoDto.from(mov))
              case Left(err)  => Left(toFailure(err))
            }
      }

  val listMovimientos: ServerEndpoint[Any, IO] =
    base.get
      .in("movimientos")
      .in(query[Option[String]]("productoId"))
      .in(query[Option[String]]("almacenId"))
      .in(query[Option[String]]("tipo"))
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(20))
      .out(jsonBody[PageDto[MovimientoDto]])
      .serverLogic[IO] { case (productoId, almacenId, tipo, page, size) =>
        (for
          prod <- optUuid(productoId, "productoId").map(_.map(ProductoId(_)))
          alm <- optUuid(almacenId, "almacenId").map(_.map(AlmacenId(_)))
          t <- optTipo(tipo)
        yield (prod, alm, t)) match
          case Left(err) => IO.pure(Left(err))
          case Right((prod, alm, t)) =>
            service.listMovimientos(prod, alm, t, page, size).map { p =>
              Right(PageDto.from(p.map(MovimientoDto.from)))
            }
      }

  val listStock: ServerEndpoint[Any, IO] =
    base.get
      .in("stock")
      .in(query[Option[String]]("q"))
      .in(query[Option[String]]("productoId"))
      .in(query[Option[String]]("almacenId"))
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(50))
      .out(jsonBody[PageDto[StockItemDto]])
      .serverLogic[IO] { case (q, productoId, almacenId, page, size) =>
        (for
          prod <- optUuid(productoId, "productoId").map(_.map(ProductoId(_)))
          alm <- optUuid(almacenId, "almacenId").map(_.map(AlmacenId(_)))
        yield (prod, alm)) match
          case Left(err) => IO.pure(Left(err))
          case Right((prod, alm)) =>
            service.listStock(q, prod, alm, page, size).map { p =>
              Right(PageDto.from(p.map(StockItemDto.from)))
            }
      }

  val listAlertas: ServerEndpoint[Any, IO] =
    base.get
      .in("alertas")
      .in(query[Option[Boolean]]("pendientes"))
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(50))
      .out(jsonBody[PageDto[AlertaDto]])
      .serverLogic[IO] { case (pendientes, page, size) =>
        service.listAlertas(pendientes.getOrElse(true), page, size).map { p =>
          Right(PageDto.from(p.map(AlertaDto.from)))
        }
      }

  val atenderAlerta: ServerEndpoint[Any, IO] =
    base.patch
      .in("alertas" / path[String]("id") / "atender")
      .out(statusCode(StatusCode.NoContent))
      .serverLogic[IO] { id =>
        parseId(id) match
          case None =>
            IO.pure(Left(ApiErrors.validation(List(s"id: UUID inválido ($id)"))))
          case Some(alertId) =>
            service.atenderAlerta(alertId).map {
              case true  => Right(())
              case false => Left(ApiErrors.notFound(s"Alerta $id no existe"))
            }
      }

  val registrarConteo: ServerEndpoint[Any, IO] =
    base.post
      .in("conteos")
      .in(jsonBody[ConteoInputDto])
      .out(jsonBody[ConteoDto])
      .serverLogic[IO] { input =>
        input.toDomain match
          case Left(error) => IO.pure(Left(ApiErrors.validation(List(error))))
          case Right(domain) =>
            service.registrarConteo(domain).map {
              case Right(conteo) => Right(ConteoDto.from(conteo))
              case Left(err)     => Left(toFailure(err))
            }
      }

  val reporteRotacion: ServerEndpoint[Any, IO] =
    base.get
      .in("reportes" / "rotacion")
      .in(query[Option[String]]("desde"))
      .in(query[Option[String]]("hasta"))
      .in(query[Option[String]]("almacenId"))
      .out(jsonBody[List[RotacionItemDto]])
      .serverLogic[IO] { case (desde, hasta, almacenId) =>
        val inicioMes = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1)
          .atStartOfDay(ZoneOffset.UTC).toInstant
        (for
          d <- optInstant(desde, "desde", inicioMes)
          h <- optInstant(hasta, "hasta", Instant.now(), finDeDia = true)
          alm <- optUuid(almacenId, "almacenId").map(_.map(AlmacenId(_)))
        yield (d, h, alm)) match
          case Left(err) => IO.pure(Left(err))
          case Right((d, h, alm)) =>
            service.reporteRotacion(d, h, alm).map { items =>
              Right(items.map(RotacionItemDto.from))
            }
      }

  val all: List[ServerEndpoint[Any, IO]] =
    List(
      registrarMovimiento,
      listMovimientos,
      listStock,
      listAlertas,
      atenderAlerta,
      registrarConteo,
      reporteRotacion
    )
