package erp.domain.seguridad

import java.time.Instant
import java.util.UUID

final case class RolInput(nombre: String, descripcion: Option[String])

final case class Rol(
    id: UUID,
    nombre: String,
    descripcion: Option[String],
    activo: Boolean,
    createdAt: Instant
)
