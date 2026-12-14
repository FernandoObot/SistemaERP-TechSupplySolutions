package erp.application.maestra

import erp.application.{EmpleadoRepository, Page}
import erp.domain.EmpleadoId
import erp.domain.maestra.{Empleado, EmpleadoInput}

final class EmpleadoService[F[_]](repo: EmpleadoRepository[F]):
  def create(input: EmpleadoInput): F[Empleado] =
    repo.create(Empleado.from(input))

  def find(id: EmpleadoId): F[Option[Empleado]] =
    repo.find(id)

  def list(page: Int, size: Int): F[Page[Empleado]] =
    repo.list(page, size)

  def update(id: EmpleadoId, input: EmpleadoInput): F[Option[Empleado]] =
    repo.update(id, Empleado.from(input, id = id))

  def delete(id: EmpleadoId): F[Boolean] =
    repo.softDelete(id)
