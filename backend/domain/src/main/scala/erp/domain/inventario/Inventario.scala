package erp.domain.inventario

import erp.domain.{AlmacenId, ProductoId}

import java.time.Instant
import java.util.UUID

enum TipoMovimiento:
  case Entrada, Salida, Ajuste

enum TipoAlerta:
  case StockBajo, StockMaximo, Obsolescencia

/** Entrada de un movimiento de inventario.
  *
  * Para `Entrada` y `Salida`, `cantidad` es la cantidad que se suma/resta.
  * Para `Ajuste`, `cantidad` es la **diferencia con signo** (positiva suma,
  * negativa resta) y `motivo` es obligatorio. Los conteos físicos absolutos
  * se registran con `ConteoInput`.
  */
final case class MovimientoInput(
    tipo: TipoMovimiento,
    productoId: ProductoId,
    almacenId: AlmacenId,
    cantidad: Int,
    referencia: Option[String],
    motivo: Option[String]
)

final case class Movimiento(
    id: UUID,
    tipo: TipoMovimiento,
    productoId: ProductoId,
    almacenId: AlmacenId,
    cantidad: Int,
    referencia: Option[String],
    motivo: Option[String],
    usuarioId: Option[String],
    fecha: Instant
)

final case class StockItem(
    productoId: ProductoId,
    sku: String,
    productoNombre: String,
    puntoReorden: Int,
    almacenId: AlmacenId,
    almacenCodigo: String,
    almacenNombre: String,
    cantidad: Int,
    reservado: Int,
    actualizadoEn: Instant
):
  def disponible: Int        = cantidad - reservado
  def bajoMinimo: Boolean    = puntoReorden > 0 && cantidad <= puntoReorden

final case class Alerta(
    id: UUID,
    productoId: ProductoId,
    almacenId: AlmacenId,
    tipo: TipoAlerta,
    mensaje: String,
    atendida: Boolean,
    fecha: Instant
)

final case class ConteoItemInput(productoId: ProductoId, cantidadFisica: Int)

final case class ConteoInput(
    almacenId: AlmacenId,
    observaciones: Option[String],
    items: List[ConteoItemInput]
)

final case class ConteoAjuste(
    productoId: ProductoId,
    stockAnterior: Int,
    cantidadFisica: Int,
    diferencia: Int,
    ajustado: Boolean
)

final case class Conteo(
    id: UUID,
    almacenId: AlmacenId,
    observaciones: Option[String],
    fecha: Instant,
    ajustes: List[ConteoAjuste]
)

final case class RotacionItem(
    productoId: ProductoId,
    sku: String,
    nombre: String,
    entradas: Long,
    salidas: Long,
    stockActual: Long,
    consumoValor: BigDecimal,
    claseAbc: String
)

object Inventario:

  /** Diferencia entre el conteo físico y el stock del sistema. Positiva = sobra. */
  def diferencia(stockAnterior: Int, cantidadFisica: Int): Int =
    cantidadFisica - stockAnterior

  /** Clasificación ABC por valor de consumo acumulado (Pareto 80/95).
    * Devuelve los elementos ordenados por consumo descendente con su clase.
    */
  def clasificarAbc(items: List[RotacionItem]): List[RotacionItem] =
    val total = items.map(_.consumoValor).sum
    if total <= 0 then items.map(_.copy(claseAbc = "C"))
    else
      val ordenados = items.sortBy(i => -i.consumoValor.doubleValue)
      val (_, reversed) = ordenados.foldLeft((BigDecimal(0), List.empty[RotacionItem])) {
        case ((acumulado, acc), item) =>
          val siguiente = acumulado + item.consumoValor
          val porcentaje = (siguiente / total * 100).toDouble
          val clase =
            if porcentaje <= 80.0 then "A"
            else if porcentaje <= 95.0 then "B"
            else "C"
          (siguiente, item.copy(claseAbc = clase) :: acc)
      }
      reversed.reverse
