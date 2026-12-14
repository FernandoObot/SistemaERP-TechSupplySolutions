package erp.adapters.http

import erp.application.seguridad.{CrearUsuarioInput, UsuarioCuenta}
import erp.domain.seguridad.{Rol, RolInput}
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

final case class CrearUsuarioInputDto(
    email: String,
    password: String,
    nombre: Option[String],
    role: String
):
  def toDomain: CrearUsuarioInput =
    CrearUsuarioInput(email, password, nombre, role)

object CrearUsuarioInputDto:
  given Encoder[CrearUsuarioInputDto] = deriveEncoder
  given Decoder[CrearUsuarioInputDto] = deriveDecoder
  given Schema[CrearUsuarioInputDto]  = Schema.derived

final case class ActualizarRolInputDto(role: String)

object ActualizarRolInputDto:
  given Encoder[ActualizarRolInputDto] = deriveEncoder
  given Decoder[ActualizarRolInputDto] = deriveDecoder
  given Schema[ActualizarRolInputDto]  = Schema.derived

final case class UsuarioCuentaDto(
    id: String,
    email: String,
    nombre: Option[String],
    role: String,
    creadoEn: Option[String],
    ultimoAcceso: Option[String],
    activo: Boolean
)

object UsuarioCuentaDto:
  given Encoder[UsuarioCuentaDto] = deriveEncoder
  given Decoder[UsuarioCuentaDto] = deriveDecoder
  given Schema[UsuarioCuentaDto]  = Schema.derived

  def from(u: UsuarioCuenta): UsuarioCuentaDto =
    UsuarioCuentaDto(u.id, u.email, u.nombre, u.role, u.creadoEn, u.ultimoAcceso, u.activo)

final case class RolInputDto(nombre: String, descripcion: Option[String]):
  def toDomain: RolInput = RolInput(nombre, descripcion)

object RolInputDto:
  given Encoder[RolInputDto] = deriveEncoder
  given Decoder[RolInputDto] = deriveDecoder
  given Schema[RolInputDto]  = Schema.derived

final case class RolDto(
    id: String,
    nombre: String,
    descripcion: Option[String],
    activo: Boolean
)

object RolDto:
  given Encoder[RolDto] = deriveEncoder
  given Decoder[RolDto] = deriveDecoder
  given Schema[RolDto]  = Schema.derived

  def from(r: Rol): RolDto = RolDto(r.id.toString, r.nombre, r.descripcion, r.activo)
