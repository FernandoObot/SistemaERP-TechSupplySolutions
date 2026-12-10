package erp.domain.rrhh

import erp.domain.{EmpleadoId, NominaId}

import java.time.Instant
import java.util.UUID

enum EstadoNomina:
  case Registrada, Pagada, Anulada

final case class NominaInput(periodo: String)

final case class DetalleNomina(
    id: UUID,
    empleadoId: EmpleadoId,
    nombre: String,
    departamento: String,
    salarioBase: BigDecimal,
    percepciones: BigDecimal,
    deducciones: BigDecimal,
    neto: BigDecimal
)

final case class Nomina(
    id: NominaId,
    periodo: String,
    fecha: Instant,
    total: BigDecimal,
    estado: EstadoNomina,
    detalles: List[DetalleNomina]
)

final case class CostoDepartamento(
    departamento: String,
    empleados: Long,
    total: BigDecimal
)

object Rrhh:
  def neto(percepciones: BigDecimal, deducciones: BigDecimal): BigDecimal =
    (percepciones - deducciones).setScale(2, BigDecimal.RoundingMode.HALF_UP)

  def normalizarPeriodo(periodo: String): String =
    periodo.trim
