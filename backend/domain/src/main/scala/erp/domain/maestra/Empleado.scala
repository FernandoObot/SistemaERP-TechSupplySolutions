package erp.domain.maestra

import erp.domain.EmpleadoId

import java.time.Instant

final case class EmpleadoInput(
    nombre: String,
    email: Option[String],
    puesto: String,
    departamento: String,
    salario: BigDecimal,
    activo: Boolean
)

final case class Empleado(
    id: EmpleadoId,
    nombre: String,
    email: Option[String],
    puesto: String,
    departamento: String,
    salario: BigDecimal,
    activo: Boolean,
    version: Int,
    createdAt: Instant,
    updatedAt: Instant
)

object Empleado:
  def from(
      input: EmpleadoInput,
      id: EmpleadoId = EmpleadoId.random(),
      now: Instant = Instant.now()
  ): Empleado =
    Empleado(
      id = id,
      nombre = input.nombre.trim,
      email = input.email.map(_.trim).filter(_.nonEmpty),
      puesto = input.puesto.trim,
      departamento = input.departamento.trim,
      salario = input.salario,
      activo = input.activo,
      version = 1,
      createdAt = now,
      updatedAt = now
    )
