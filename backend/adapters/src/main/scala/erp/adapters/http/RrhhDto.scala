package erp.adapters.http

import erp.domain.rrhh.*
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import sttp.tapir.Schema

final case class NominaInputDto(periodo: String):
  def toDomain: NominaInput = NominaInput(periodo)

object NominaInputDto:
  given Encoder[NominaInputDto] = deriveEncoder
  given Decoder[NominaInputDto] = deriveDecoder
  given Schema[NominaInputDto]  = Schema.derived

final case class DetalleNominaDto(
    id: String,
    empleadoId: String,
    nombre: String,
    departamento: String,
    salarioBase: BigDecimal,
    percepciones: BigDecimal,
    deducciones: BigDecimal,
    neto: BigDecimal
)

object DetalleNominaDto:
  given Encoder[DetalleNominaDto] = deriveEncoder
  given Decoder[DetalleNominaDto] = deriveDecoder
  given Schema[DetalleNominaDto]  = Schema.derived

  def from(d: DetalleNomina): DetalleNominaDto =
    DetalleNominaDto(
      d.id.toString,
      d.empleadoId.value.toString,
      d.nombre,
      d.departamento,
      d.salarioBase,
      d.percepciones,
      d.deducciones,
      d.neto
    )

final case class NominaDto(
    id: String,
    periodo: String,
    fecha: String,
    total: BigDecimal,
    estado: String,
    detalles: List[DetalleNominaDto]
)

object NominaDto:
  given Encoder[NominaDto] = deriveEncoder
  given Decoder[NominaDto] = deriveDecoder
  given Schema[NominaDto]  = Schema.derived

  def from(n: Nomina): NominaDto =
    NominaDto(
      n.id.value.toString,
      n.periodo,
      n.fecha.toString,
      n.total,
      n.estado.toString.toUpperCase,
      n.detalles.map(DetalleNominaDto.from)
    )

final case class CostoDepartamentoDto(departamento: String, empleados: Long, total: BigDecimal)

object CostoDepartamentoDto:
  given Encoder[CostoDepartamentoDto] = deriveEncoder
  given Decoder[CostoDepartamentoDto] = deriveDecoder
  given Schema[CostoDepartamentoDto]  = Schema.derived

  def from(c: CostoDepartamento): CostoDepartamentoDto =
    CostoDepartamentoDto(c.departamento, c.empleados, c.total)
