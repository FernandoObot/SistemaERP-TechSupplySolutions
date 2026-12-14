package erp.adapters.http

import erp.domain.CuentaContableId
import erp.domain.contabilidad.{Naturaleza, PlanCuenta, PlanCuentaInput, TipoCuenta}
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

import java.util.UUID
import scala.util.Try

final case class PlanCuentaInputDto(
    codigo: String,
    nombre: String,
    tipo: String,
    naturaleza: String,
    nivel: Int,
    padreId: Option[String],
    activa: Boolean
):
  def toDomain: Either[String, PlanCuentaInput] =
    for
      tipoDomain <- TipoCuenta.values
        .find(_.toString.equalsIgnoreCase(tipo.trim))
        .toRight(s"tipo inválido: $tipo")
      naturalezaDomain <- Naturaleza.values
        .find(_.toString.equalsIgnoreCase(naturaleza.trim))
        .toRight(s"naturaleza inválida: $naturaleza")
      padre <- padreId.map(_.trim).filter(_.nonEmpty) match
        case None => Right(None)
        case Some(v) =>
          Try(UUID.fromString(v)).toEither
            .left.map(_ => s"padreId inválido: $v")
            .map(id => Some(CuentaContableId(id)))
    yield PlanCuentaInput(
      codigo = codigo,
      nombre = nombre,
      tipo = tipoDomain,
      naturaleza = naturalezaDomain,
      nivel = nivel,
      padreId = padre,
      activa = activa
    )

object PlanCuentaInputDto:
  given Encoder[PlanCuentaInputDto] = deriveEncoder
  given Decoder[PlanCuentaInputDto] = deriveDecoder
  given Schema[PlanCuentaInputDto]  = Schema.derived

final case class PlanCuentaDto(
    id: String,
    codigo: String,
    nombre: String,
    tipo: String,
    naturaleza: String,
    nivel: Int,
    padreId: Option[String],
    activa: Boolean,
    version: Int
)

object PlanCuentaDto:
  given Encoder[PlanCuentaDto] = deriveEncoder
  given Decoder[PlanCuentaDto] = deriveDecoder
  given Schema[PlanCuentaDto]  = Schema.derived

  def from(c: PlanCuenta): PlanCuentaDto =
    PlanCuentaDto(
      id = c.id.value.toString,
      codigo = c.codigo,
      nombre = c.nombre,
      tipo = c.tipo.toString.toUpperCase,
      naturaleza = c.naturaleza.toString.toUpperCase,
      nivel = c.nivel,
      padreId = c.padreId.map(_.value.toString),
      activa = c.activa,
      version = c.version
    )
