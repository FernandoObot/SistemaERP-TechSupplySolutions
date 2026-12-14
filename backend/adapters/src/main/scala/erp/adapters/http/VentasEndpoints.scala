package erp.adapters.http

import cats.effect.IO
import erp.application.ventas.VentasService
import erp.domain.{CotizacionId, CuentaCobrarId, DomainError, OrdenVentaId}
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.util.UUID
import scala.util.Try

final class VentasEndpoints(service: VentasService[IO]):

  private val base = endpoint.in("api" / "v1").errorOut(ApiErrors.output)

  private def parseUuid(value: String): Option[UUID] = Try(UUID.fromString(value)).toOption

  private def toFailure(e: DomainError): ApiErrors.Failure =
    e match
      case DomainError.NotFound(_, _)      => ApiErrors.notFound(e.message)
      case DomainError.Validation(details) => ApiErrors.validation(details)
      case DomainError.Business(message)   => ApiErrors.business(message)
      case DomainError.Conflict(message)   => ApiErrors.conflict(message)

  private val invalidId = (id: String) => ApiErrors.validation(List(s"id: UUID inválido ($id)"))

  // ---------------------------------------------------------------------------
  // Cotizaciones
  // ---------------------------------------------------------------------------

  private val cotizaciones = base.in("cotizaciones")

  val listCotizaciones: ServerEndpoint[Any, IO] =
    cotizaciones.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(20))
      .out(jsonBody[PageDto[CotizacionDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.listCotizaciones(page, size).map(p => PageDto.from(p.map(CotizacionDto.from)))
      }

  val createCotizacion: ServerEndpoint[Any, IO] =
    cotizaciones.post
      .in(jsonBody[CotizacionInputDto])
      .out(jsonBody[CotizacionDto])
      .serverLogic[IO] { input =>
        input.toDomain match
          case Left(error) => IO.pure(Left(ApiErrors.validation(List(error))))
          case Right(domain) =>
            service.createCotizacion(domain).map {
              case Right(cot) => Right(CotizacionDto.from(cot))
              case Left(err)  => Left(toFailure(err))
            }
      }

  val findCotizacion: ServerEndpoint[Any, IO] =
    cotizaciones.get
      .in(path[String]("id"))
      .out(jsonBody[CotizacionDto])
      .serverLogic[IO] { id =>
        parseUuid(id).map(CotizacionId(_)) match
          case None => IO.pure(Left(invalidId(id)))
          case Some(cid) =>
            service.findCotizacion(cid).map {
              case Some(cot) => Right(CotizacionDto.from(cot))
              case None      => Left(ApiErrors.notFound(s"Cotización $id no existe"))
            }
      }

  val convertirCotizacion: ServerEndpoint[Any, IO] =
    cotizaciones.post
      .in(path[String]("id") / "convertir")
      .in(jsonBody[ConvertirCotizacionInputDto])
      .out(jsonBody[OrdenVentaDto])
      .serverLogic[IO] { case (id, input) =>
        (parseUuid(id).map(CotizacionId(_)), input.toDomain) match
          case (None, _)         => IO.pure(Left(invalidId(id)))
          case (_, Left(error))  => IO.pure(Left(ApiErrors.validation(List(error))))
          case (Some(cid), Right(almacenId)) =>
            service.convertirCotizacion(cid, almacenId).map {
              case Right(ov) => Right(OrdenVentaDto.from(ov))
              case Left(err) => Left(toFailure(err))
            }
      }

  // ---------------------------------------------------------------------------
  // Órdenes de venta
  // ---------------------------------------------------------------------------

  private val ordenes = base.in("ordenes-venta")

  val listOrdenes: ServerEndpoint[Any, IO] =
    ordenes.get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(20))
      .out(jsonBody[PageDto[OrdenVentaDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.listOrdenesVenta(page, size).map(p => PageDto.from(p.map(OrdenVentaDto.from)))
      }

  val findOrden: ServerEndpoint[Any, IO] =
    ordenes.get
      .in(path[String]("id"))
      .out(jsonBody[OrdenVentaDto])
      .serverLogic[IO] { id =>
        parseUuid(id).map(OrdenVentaId(_)) match
          case None => IO.pure(Left(invalidId(id)))
          case Some(oid) =>
            service.findOrdenVenta(oid).map {
              case Some(ov) => Right(OrdenVentaDto.from(ov))
              case None     => Left(ApiErrors.notFound(s"Orden de venta $id no existe"))
            }
      }

  val confirmarOrden: ServerEndpoint[Any, IO] =
    ordenes.post
      .in(path[String]("id") / "confirmar")
      .out(jsonBody[OrdenVentaDto])
      .serverLogic[IO] { id =>
        parseUuid(id).map(OrdenVentaId(_)) match
          case None => IO.pure(Left(invalidId(id)))
          case Some(oid) =>
            service.confirmarOrden(oid).map {
              case Right(ov) => Right(OrdenVentaDto.from(ov))
              case Left(err) => Left(toFailure(err))
            }
      }

  val facturarOrden: ServerEndpoint[Any, IO] =
    ordenes.post
      .in(path[String]("id") / "facturar")
      .out(jsonBody[FacturaDto])
      .serverLogic[IO] { id =>
        parseUuid(id).map(OrdenVentaId(_)) match
          case None => IO.pure(Left(invalidId(id)))
          case Some(oid) =>
            service.facturarOrden(oid).map {
              case Right(factura) => Right(FacturaDto.from(factura))
              case Left(err)      => Left(toFailure(err))
            }
      }

  // ---------------------------------------------------------------------------
  // Facturas y cuentas por cobrar
  // ---------------------------------------------------------------------------

  val listFacturas: ServerEndpoint[Any, IO] =
    base.in("facturas").get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(20))
      .out(jsonBody[PageDto[FacturaDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.listFacturas(page, size).map(p => PageDto.from(p.map(FacturaDto.from)))
      }

  val listCuentas: ServerEndpoint[Any, IO] =
    base.in("cuentas-por-cobrar").get
      .in(query[Int]("page").default(0))
      .in(query[Int]("size").default(20))
      .out(jsonBody[PageDto[CuentaPorCobrarDto]])
      .serverLogicSuccess[IO] { (page, size) =>
        service.listCuentasPorCobrar(page, size).map(p => PageDto.from(p.map(CuentaPorCobrarDto.from)))
      }

  val registrarPago: ServerEndpoint[Any, IO] =
    base.in("cuentas-por-cobrar").post
      .in(path[String]("id") / "pagos")
      .in(jsonBody[PagoInputDto])
      .out(jsonBody[PagoDto])
      .serverLogic[IO] { case (id, input) =>
        parseUuid(id).map(CuentaCobrarId(_)) match
          case None => IO.pure(Left(invalidId(id)))
          case Some(cid) =>
            service.registrarPago(cid, input.toDomain).map {
              case Right(pago) => Right(PagoDto.from(pago))
              case Left(err)   => Left(toFailure(err))
            }
      }

  val all: List[ServerEndpoint[Any, IO]] =
    List(
      listCotizaciones,
      createCotizacion,
      findCotizacion,
      convertirCotizacion,
      listOrdenes,
      findOrden,
      confirmarOrden,
      facturarOrden,
      listFacturas,
      listCuentas,
      registrarPago
    )
