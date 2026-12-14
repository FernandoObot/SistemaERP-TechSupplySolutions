package erp.adapters.http

import cats.syntax.all.*
import erp.domain.CuentaContableId
import erp.domain.contabilidad.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

import java.util.UUID
import scala.util.Try

private def parseContaUuid(value: String): Either[String, UUID] =
  Try(UUID.fromString(value)).toEither.left.map(_ => s"UUID inválido: $value")

final case class LineaAsientoInputDto(
    cuentaId: String,
    debe: BigDecimal,
    haber: BigDecimal,
    descripcion: Option[String]
)

object LineaAsientoInputDto:
  given Encoder[LineaAsientoInputDto] = deriveEncoder
  given Decoder[LineaAsientoInputDto] = deriveDecoder
  given Schema[LineaAsientoInputDto]  = Schema.derived

final case class AsientoInputDto(
    descripcion: String,
    referencia: Option[String],
    origen: Option[String],
    lineas: List[LineaAsientoInputDto]
):
  def toDomain: Either[String, AsientoInput] =
    for
      origenDomain <- origen.map(_.trim).filter(_.nonEmpty) match
        case None => Right(OrigenAsiento.Manual)
        case Some(v) =>
          OrigenAsiento.values
            .find(_.toString.equalsIgnoreCase(v))
            .toRight(s"origen inválido: $v")
      lineasDomain <- lineas.traverse { l =>
        parseContaUuid(l.cuentaId)
          .map(cid => LineaAsientoInput(CuentaContableId(cid), l.debe, l.haber, l.descripcion))
      }
    yield AsientoInput(descripcion, referencia, origenDomain, lineasDomain)

object AsientoInputDto:
  given Encoder[AsientoInputDto] = deriveEncoder
  given Decoder[AsientoInputDto] = deriveDecoder
  given Schema[AsientoInputDto]  = Schema.derived

final case class LineaAsientoDto(
    id: String,
    cuentaId: String,
    codigo: String,
    nombre: String,
    debe: BigDecimal,
    haber: BigDecimal,
    descripcion: Option[String]
)

object LineaAsientoDto:
  given Encoder[LineaAsientoDto] = deriveEncoder
  given Decoder[LineaAsientoDto] = deriveDecoder
  given Schema[LineaAsientoDto]  = Schema.derived

  def from(l: LineaAsiento): LineaAsientoDto =
    LineaAsientoDto(
      l.id.toString,
      l.cuentaId.value.toString,
      l.codigo,
      l.nombre,
      l.debe,
      l.haber,
      l.descripcion
    )

final case class AsientoDto(
    id: String,
    numero: String,
    fecha: String,
    descripcion: String,
    referencia: Option[String],
    origen: String,
    estado: String,
    totalDebe: BigDecimal,
    totalHaber: BigDecimal,
    lineas: List[LineaAsientoDto]
)

object AsientoDto:
  given Encoder[AsientoDto] = deriveEncoder
  given Decoder[AsientoDto] = deriveDecoder
  given Schema[AsientoDto]  = Schema.derived

  def from(a: Asiento): AsientoDto =
    AsientoDto(
      id = a.id.value.toString,
      numero = a.numero,
      fecha = a.fecha.toString,
      descripcion = a.descripcion,
      referencia = a.referencia,
      origen = a.origen.toString.toUpperCase,
      estado = a.estado.toString.toUpperCase,
      totalDebe = a.totalDebe,
      totalHaber = a.totalHaber,
      lineas = a.lineas.map(LineaAsientoDto.from)
    )

final case class BalanceRowDto(
    codigo: String,
    nombre: String,
    tipo: String,
    debe: BigDecimal,
    haber: BigDecimal,
    saldo: BigDecimal
)

object BalanceRowDto:
  given Encoder[BalanceRowDto] = deriveEncoder
  given Decoder[BalanceRowDto] = deriveDecoder
  given Schema[BalanceRowDto]  = Schema.derived

  def from(b: BalanceRow): BalanceRowDto =
    BalanceRowDto(b.codigo, b.nombre, b.tipo.toString.toUpperCase, b.debe, b.haber, b.saldo)

final case class EstadoResultadosDto(
    ingresos: BigDecimal,
    gastos: BigDecimal,
    utilidad: BigDecimal
)

object EstadoResultadosDto:
  given Encoder[EstadoResultadosDto] = deriveEncoder
  given Decoder[EstadoResultadosDto] = deriveDecoder
  given Schema[EstadoResultadosDto]  = Schema.derived

  def from(e: EstadoResultados): EstadoResultadosDto =
    EstadoResultadosDto(e.ingresos, e.gastos, e.utilidad)

final case class BalanceGeneralDto(
    activo: BigDecimal,
    pasivo: BigDecimal,
    capital: BigDecimal,
    ecuacion: BigDecimal
)

object BalanceGeneralDto:
  given Encoder[BalanceGeneralDto] = deriveEncoder
  given Decoder[BalanceGeneralDto] = deriveDecoder
  given Schema[BalanceGeneralDto]  = Schema.derived

  def from(b: BalanceGeneral): BalanceGeneralDto =
    BalanceGeneralDto(b.activo, b.pasivo, b.capital, b.ecuacion)
