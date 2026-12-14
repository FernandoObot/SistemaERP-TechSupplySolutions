package erp.domain.maestra

import erp.domain.ClienteId

import java.time.Instant

final case class ClienteInput(
    nombre: String,
    contacto: Option[String],
    email: Option[String],
    telefono: Option[String],
    direccion: Option[String],
    limiteCredito: BigDecimal,
    zonaEntrega: Option[String],
    activo: Boolean
)

final case class Cliente(
    id: ClienteId,
    nombre: String,
    contacto: Option[String],
    email: Option[String],
    telefono: Option[String],
    direccion: Option[String],
    limiteCredito: BigDecimal,
    saldo: BigDecimal,
    zonaEntrega: Option[String],
    activo: Boolean,
    version: Int,
    createdAt: Instant,
    updatedAt: Instant
)

object Cliente:
  def from(
      input: ClienteInput,
      id: ClienteId = ClienteId.random(),
      now: Instant = Instant.now()
  ): Cliente =
    Cliente(
      id = id,
      nombre = input.nombre.trim,
      contacto = input.contacto.map(_.trim).filter(_.nonEmpty),
      email = input.email.map(_.trim).filter(_.nonEmpty),
      telefono = input.telefono.map(_.trim).filter(_.nonEmpty),
      direccion = input.direccion.map(_.trim).filter(_.nonEmpty),
      limiteCredito = input.limiteCredito,
      saldo = BigDecimal(0),
      zonaEntrega = input.zonaEntrega.map(_.trim).filter(_.nonEmpty),
      activo = input.activo,
      version = 1,
      createdAt = now,
      updatedAt = now
    )
