package erp.domain.contabilidad

import erp.domain.{AsientoId, CuentaContableId}

import java.time.Instant
import java.util.UUID

enum TipoCuenta:
  case Activo, Pasivo, Capital, Ingreso, Gasto

enum Naturaleza:
  case Deudora, Acreedora

enum OrigenAsiento:
  case Manual, Compra, Venta, Pago, Nomina, Ajuste

enum EstadoAsiento:
  case Registrado, Anulado

final case class PlanCuentaInput(
    codigo: String,
    nombre: String,
    tipo: TipoCuenta,
    naturaleza: Naturaleza,
    nivel: Int,
    padreId: Option[CuentaContableId],
    activa: Boolean
)

final case class PlanCuenta(
    id: CuentaContableId,
    codigo: String,
    nombre: String,
    tipo: TipoCuenta,
    naturaleza: Naturaleza,
    nivel: Int,
    padreId: Option[CuentaContableId],
    activa: Boolean,
    version: Int,
    createdAt: Instant,
    updatedAt: Instant
)

final case class LineaAsientoInput(
    cuentaId: CuentaContableId,
    debe: BigDecimal,
    haber: BigDecimal,
    descripcion: Option[String]
)

final case class AsientoInput(
    descripcion: String,
    referencia: Option[String],
    origen: OrigenAsiento,
    lineas: List[LineaAsientoInput]
)

final case class LineaAsiento(
    id: UUID,
    cuentaId: CuentaContableId,
    codigo: String,
    nombre: String,
    debe: BigDecimal,
    haber: BigDecimal,
    descripcion: Option[String]
)

final case class Asiento(
    id: AsientoId,
    numero: String,
    fecha: Instant,
    descripcion: String,
    referencia: Option[String],
    origen: OrigenAsiento,
    estado: EstadoAsiento,
    lineas: List[LineaAsiento]
):
  def totalDebe: BigDecimal  = Contabilidad.redondear(lineas.map(_.debe).sum)
  def totalHaber: BigDecimal = Contabilidad.redondear(lineas.map(_.haber).sum)

final case class BalanceRow(
    codigo: String,
    nombre: String,
    tipo: TipoCuenta,
    debe: BigDecimal,
    haber: BigDecimal
):
  def saldo: BigDecimal = Contabilidad.saldo(tipo, debe, haber)

final case class EstadoResultados(
    ingresos: BigDecimal,
    gastos: BigDecimal,
    utilidad: BigDecimal
)

final case class BalanceGeneral(
    activo: BigDecimal,
    pasivo: BigDecimal,
    capital: BigDecimal,
    ecuacion: BigDecimal
)

final case class MayorRow(
    numero: String,
    fecha: Instant,
    descripcion: String,
    debe: BigDecimal,
    haber: BigDecimal,
    saldoAcumulado: BigDecimal
)

object Contabilidad:

  def redondear(value: BigDecimal): BigDecimal =
    value.setScale(2, BigDecimal.RoundingMode.HALF_UP)

  /** Saldo según la naturaleza del tipo de cuenta. */
  def saldo(tipo: TipoCuenta, debe: BigDecimal, haber: BigDecimal): BigDecimal =
    redondear(
      tipo match
        case TipoCuenta.Activo | TipoCuenta.Gasto => debe - haber
        case _                                    => haber - debe
    )

  def sumaSaldo(rows: List[BalanceRow], tipo: TipoCuenta): BigDecimal =
    redondear(rows.filter(_.tipo == tipo).map(_.saldo).sum)

  def estadoResultados(rows: List[BalanceRow]): EstadoResultados =
    val ingresos = sumaSaldo(rows, TipoCuenta.Ingreso)
    val gastos = sumaSaldo(rows, TipoCuenta.Gasto)
    EstadoResultados(ingresos, gastos, redondear(ingresos - gastos))

  def balanceGeneral(rows: List[BalanceRow]): BalanceGeneral =
    val activo = sumaSaldo(rows, TipoCuenta.Activo)
    val pasivo = sumaSaldo(rows, TipoCuenta.Pasivo)
    val capital = sumaSaldo(rows, TipoCuenta.Capital)
    BalanceGeneral(activo, pasivo, capital, redondear(activo - (pasivo + capital)))
