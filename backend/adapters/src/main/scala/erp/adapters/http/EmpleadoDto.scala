package erp.adapters.http

import erp.domain.maestra.{Empleado, EmpleadoInput}
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

final case class EmpleadoInputDto(
    nombre: String,
    email: Option[String],
    puesto: String,
    departamento: String,
    salario: BigDecimal,
    activo: Boolean
):
  def toDomain: EmpleadoInput =
    EmpleadoInput(nombre, email, puesto, departamento, salario, activo)

object EmpleadoInputDto:
  given Encoder[EmpleadoInputDto] = deriveEncoder
  given Decoder[EmpleadoInputDto] = deriveDecoder
  given Schema[EmpleadoInputDto]  = Schema.derived

final case class EmpleadoDto(
    id: String,
    nombre: String,
    email: Option[String],
    puesto: String,
    departamento: String,
    salario: BigDecimal,
    activo: Boolean,
    version: Int
)

object EmpleadoDto:
  given Encoder[EmpleadoDto] = deriveEncoder
  given Decoder[EmpleadoDto] = deriveDecoder
  given Schema[EmpleadoDto]  = Schema.derived

  def from(e: Empleado): EmpleadoDto =
    EmpleadoDto(
      e.id.value.toString,
      e.nombre,
      e.email,
      e.puesto,
      e.departamento,
      e.salario,
      e.activo,
      e.version
    )
