package erp.application.contabilidad

import erp.application.{Page, PlanCuentaRepository}
import erp.domain.CuentaContableId
import erp.domain.contabilidad.{PlanCuenta, PlanCuentaInput}

final class PlanCuentaService[F[_]](repo: PlanCuentaRepository[F]):
  def create(input: PlanCuentaInput, now: java.time.Instant = java.time.Instant.now()): F[PlanCuenta] =
    repo.create(
      PlanCuenta(
        id = CuentaContableId.random(),
        codigo = input.codigo.trim,
        nombre = input.nombre.trim,
        tipo = input.tipo,
        naturaleza = input.naturaleza,
        nivel = input.nivel,
        padreId = input.padreId,
        activa = input.activa,
        version = 1,
        createdAt = now,
        updatedAt = now
      )
    )

  def find(id: CuentaContableId): F[Option[PlanCuenta]] = repo.find(id)

  def list(page: Int, size: Int): F[Page[PlanCuenta]] = repo.list(page, size)

  def update(id: CuentaContableId, input: PlanCuentaInput): F[Option[PlanCuenta]] =
    repo.update(
      id,
      PlanCuenta(
        id = id,
        codigo = input.codigo.trim,
        nombre = input.nombre.trim,
        tipo = input.tipo,
        naturaleza = input.naturaleza,
        nivel = input.nivel,
        padreId = input.padreId,
        activa = input.activa,
        version = 1,
        createdAt = java.time.Instant.now(),
        updatedAt = java.time.Instant.now()
      )
    )

  def delete(id: CuentaContableId): F[Boolean] = repo.softDelete(id)
