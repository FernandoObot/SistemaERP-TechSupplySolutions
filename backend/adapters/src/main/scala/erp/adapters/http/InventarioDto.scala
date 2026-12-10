package erp.adapters.http

import cats.syntax.all.*
import erp.domain.{AlmacenId, ProductoId}
import erp.domain.inventario.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

import java.util.UUID
import scala.util.Try

private def parseInventarioUuid(value: String): Either[String, UUID] =
  Try(UUID.fromString(value)).toEither.left.map(_ => s"UUID inválido: $value")

final case class MovimientoInputDto(
    tipo: String,
    productoId: String,
    almacenId: String,
    cantidad: Int,
    referencia: Option[String],
    motivo: Option[String]
):
  def toDomain: Either[String, MovimientoInput] =
    for
      tipoDomain <- TipoMovimiento.values
        .find(_.toString.equalsIgnoreCase(tipo.trim))
        .toRight(s"tipo inválido: $tipo (use ENTRADA, SALIDA o AJUSTE)")
      producto <- parseInventarioUuid(productoId)
      almacen <- parseInventarioUuid(almacenId)
    yield MovimientoInput(
      tipo = tipoDomain,
      productoId = ProductoId(producto),
      almacenId = AlmacenId(almacen),
      cantidad = cantidad,
      referencia = referencia.map(_.trim).filter(_.nonEmpty),
      motivo = motivo.map(_.trim).filter(_.nonEmpty)
    )

object MovimientoInputDto:
  given Encoder[MovimientoInputDto] = deriveEncoder
  given Decoder[MovimientoInputDto] = deriveDecoder
  given Schema[MovimientoInputDto]  = Schema.derived

final case class MovimientoDto(
    id: String,
    tipo: String,
    productoId: String,
    almacenId: String,
    cantidad: Int,
    referencia: Option[String],
    motivo: Option[String],
    usuarioId: Option[String],
    fecha: String
)

object MovimientoDto:
  given Encoder[MovimientoDto] = deriveEncoder
  given Decoder[MovimientoDto] = deriveDecoder
  given Schema[MovimientoDto]  = Schema.derived

  def from(m: Movimiento): MovimientoDto =
    MovimientoDto(
      id = m.id.toString,
      tipo = m.tipo.toString.toUpperCase,
      productoId = m.productoId.value.toString,
      almacenId = m.almacenId.value.toString,
      cantidad = m.cantidad,
      referencia = m.referencia,
      motivo = m.motivo,
      usuarioId = m.usuarioId,
      fecha = m.fecha.toString
    )

final case class StockItemDto(
    productoId: String,
    sku: String,
    productoNombre: String,
    puntoReorden: Int,
    almacenId: String,
    almacenCodigo: String,
    almacenNombre: String,
    cantidad: Int,
    reservado: Int,
    disponible: Int,
    bajoMinimo: Boolean,
    actualizadoEn: String
)

object StockItemDto:
  given Encoder[StockItemDto] = deriveEncoder
  given Decoder[StockItemDto] = deriveDecoder
  given Schema[StockItemDto]  = Schema.derived

  def from(s: StockItem): StockItemDto =
    StockItemDto(
      productoId = s.productoId.value.toString,
      sku = s.sku,
      productoNombre = s.productoNombre,
      puntoReorden = s.puntoReorden,
      almacenId = s.almacenId.value.toString,
      almacenCodigo = s.almacenCodigo,
      almacenNombre = s.almacenNombre,
      cantidad = s.cantidad,
      reservado = s.reservado,
      disponible = s.disponible,
      bajoMinimo = s.bajoMinimo,
      actualizadoEn = s.actualizadoEn.toString
    )

final case class AlertaDto(
    id: String,
    productoId: String,
    almacenId: String,
    tipo: String,
    mensaje: String,
    atendida: Boolean,
    fecha: String
)

object AlertaDto:
  given Encoder[AlertaDto] = deriveEncoder
  given Decoder[AlertaDto] = deriveDecoder
  given Schema[AlertaDto]  = Schema.derived

  def from(a: Alerta): AlertaDto =
    AlertaDto(
      id = a.id.toString,
      productoId = a.productoId.value.toString,
      almacenId = a.almacenId.value.toString,
      tipo = a.tipo.toString.toUpperCase,
      mensaje = a.mensaje,
      atendida = a.atendida,
      fecha = a.fecha.toString
    )

final case class ConteoItemInputDto(productoId: String, cantidadFisica: Int)

object ConteoItemInputDto:
  given Encoder[ConteoItemInputDto] = deriveEncoder
  given Decoder[ConteoItemInputDto] = deriveDecoder
  given Schema[ConteoItemInputDto]  = Schema.derived

final case class ConteoInputDto(
    almacenId: String,
    observaciones: Option[String],
    items: List[ConteoItemInputDto]
):
  def toDomain: Either[String, ConteoInput] =
    for
      almacen <- parseInventarioUuid(almacenId)
      items <- this.items.traverse { item =>
        parseInventarioUuid(item.productoId)
          .map(pid => ConteoItemInput(ProductoId(pid), item.cantidadFisica))
      }
    yield ConteoInput(
      almacenId = AlmacenId(almacen),
      observaciones = observaciones.map(_.trim).filter(_.nonEmpty),
      items = items
    )

object ConteoInputDto:
  given Encoder[ConteoInputDto] = deriveEncoder
  given Decoder[ConteoInputDto] = deriveDecoder
  given Schema[ConteoInputDto]  = Schema.derived

final case class ConteoAjusteDto(
    productoId: String,
    stockAnterior: Int,
    cantidadFisica: Int,
    diferencia: Int,
    ajustado: Boolean
)

object ConteoAjusteDto:
  given Encoder[ConteoAjusteDto] = deriveEncoder
  given Decoder[ConteoAjusteDto] = deriveDecoder
  given Schema[ConteoAjusteDto]  = Schema.derived

  def from(a: ConteoAjuste): ConteoAjusteDto =
    ConteoAjusteDto(
      productoId = a.productoId.value.toString,
      stockAnterior = a.stockAnterior,
      cantidadFisica = a.cantidadFisica,
      diferencia = a.diferencia,
      ajustado = a.ajustado
    )

final case class ConteoDto(
    id: String,
    almacenId: String,
    observaciones: Option[String],
    fecha: String,
    ajustes: List[ConteoAjusteDto]
)

object ConteoDto:
  given Encoder[ConteoDto] = deriveEncoder
  given Decoder[ConteoDto] = deriveDecoder
  given Schema[ConteoDto]  = Schema.derived

  def from(c: Conteo): ConteoDto =
    ConteoDto(
      id = c.id.toString,
      almacenId = c.almacenId.value.toString,
      observaciones = c.observaciones,
      fecha = c.fecha.toString,
      ajustes = c.ajustes.map(ConteoAjusteDto.from)
    )

final case class RotacionItemDto(
    productoId: String,
    sku: String,
    nombre: String,
    entradas: Long,
    salidas: Long,
    stockActual: Long,
    consumoValor: BigDecimal,
    claseAbc: String
)

object RotacionItemDto:
  given Encoder[RotacionItemDto] = deriveEncoder
  given Decoder[RotacionItemDto] = deriveDecoder
  given Schema[RotacionItemDto]  = Schema.derived

  def from(r: RotacionItem): RotacionItemDto =
    RotacionItemDto(
      productoId = r.productoId.value.toString,
      sku = r.sku,
      nombre = r.nombre,
      entradas = r.entradas,
      salidas = r.salidas,
      stockActual = r.stockActual,
      consumoValor = r.consumoValor,
      claseAbc = r.claseAbc
    )
