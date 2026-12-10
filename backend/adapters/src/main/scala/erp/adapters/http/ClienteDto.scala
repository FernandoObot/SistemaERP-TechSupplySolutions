package erp.adapters.http

import erp.domain.maestra.{Cliente, ClienteInput}
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

final case class ClienteInputDto(
    nombre: String,
    contacto: Option[String],
    email: Option[String],
    telefono: Option[String],
    direccion: Option[String],
    limiteCredito: BigDecimal,
    zonaEntrega: Option[String],
    activo: Boolean
):
  def toDomain: ClienteInput =
    ClienteInput(
      nombre = nombre,
      contacto = contacto,
      email = email,
      telefono = telefono,
      direccion = direccion,
      limiteCredito = limiteCredito,
      zonaEntrega = zonaEntrega,
      activo = activo
    )

object ClienteInputDto:
  given Encoder[ClienteInputDto] = deriveEncoder
  given Decoder[ClienteInputDto] = deriveDecoder
  given Schema[ClienteInputDto]  = Schema.derived

final case class ClienteDto(
    id: String,
    nombre: String,
    contacto: Option[String],
    email: Option[String],
    telefono: Option[String],
    direccion: Option[String],
    limiteCredito: BigDecimal,
    saldo: BigDecimal,
    zonaEntrega: Option[String],
    activo: Boolean,
    version: Int
)

object ClienteDto:
  given Encoder[ClienteDto] = deriveEncoder
  given Decoder[ClienteDto] = deriveDecoder
  given Schema[ClienteDto]  = Schema.derived

  def from(c: Cliente): ClienteDto =
    ClienteDto(
      id = c.id.value.toString,
      nombre = c.nombre,
      contacto = c.contacto,
      email = c.email,
      telefono = c.telefono,
      direccion = c.direccion,
      limiteCredito = c.limiteCredito,
      saldo = c.saldo,
      zonaEntrega = c.zonaEntrega,
      activo = c.activo,
      version = c.version
    )
