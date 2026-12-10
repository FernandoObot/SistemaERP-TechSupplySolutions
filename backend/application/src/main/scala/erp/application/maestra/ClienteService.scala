package erp.application.maestra

import erp.application.{ClienteRepository, Page}
import erp.domain.ClienteId
import erp.domain.maestra.{Cliente, ClienteInput}

final class ClienteService[F[_]](repo: ClienteRepository[F]):
  def create(input: ClienteInput): F[Cliente] =
    repo.create(Cliente.from(input))

  def find(id: ClienteId): F[Option[Cliente]] =
    repo.find(id)

  def list(page: Int, size: Int): F[Page[Cliente]] =
    repo.list(page, size)

  def update(id: ClienteId, input: ClienteInput): F[Option[Cliente]] =
    repo.update(id, Cliente.from(input, id = id))

  def delete(id: ClienteId): F[Boolean] =
    repo.softDelete(id)
