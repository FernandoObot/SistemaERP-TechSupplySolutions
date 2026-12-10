package erp.application

import cats.syntax.all.*
import erp.application.validation.{AsientoValidator, PlanCuentaValidator}
import erp.domain.CuentaContableId
import erp.domain.contabilidad.*

import java.util.UUID

class ContabilidadSpec extends munit.FunSuite:

  private val cuenta1 = CuentaContableId(UUID.randomUUID())
  private val cuenta2 = CuentaContableId(UUID.randomUUID())

  private def asiento(debe: BigDecimal, haber: BigDecimal): AsientoInput =
    AsientoInput(
      descripcion = "Prueba",
      referencia = None,
      origen = OrigenAsiento.Manual,
      lineas = List(
        LineaAsientoInput(cuenta1, debe, BigDecimal(0), None),
        LineaAsientoInput(cuenta2, BigDecimal(0), haber, None)
      )
    )

  test("un asiento cuadrado es válido") {
    assert(AsientoValidator.validar(asiento(BigDecimal(100), BigDecimal(100))).isValid)
  }

  test("un asiento descuadrado es inválido") {
    assert(AsientoValidator.validar(asiento(BigDecimal(100), BigDecimal(90))).isInvalid)
  }

  test("una línea con debe y haber a la vez es inválida") {
    val input = AsientoInput(
      "Prueba",
      None,
      OrigenAsiento.Manual,
      List(
        LineaAsientoInput(cuenta1, BigDecimal(100), BigDecimal(10), None),
        LineaAsientoInput(cuenta2, BigDecimal(0), BigDecimal(90), None)
      )
    )
    assert(AsientoValidator.validar(input).isInvalid)
  }

  test("un asiento con menos de dos líneas es inválido") {
    val input = AsientoInput(
      "Prueba",
      None,
      OrigenAsiento.Manual,
      List(LineaAsientoInput(cuenta1, BigDecimal(100), BigDecimal(0), None))
    )
    assert(AsientoValidator.validar(input).isInvalid)
  }

  test("una cuenta con código y nivel válidos pasa la validación") {
    val input = PlanCuentaInput(
      codigo = "1101",
      nombre = "Caja",
      tipo = TipoCuenta.Activo,
      naturaleza = Naturaleza.Deudora,
      nivel = 1,
      padreId = None,
      activa = true
    )
    assert(PlanCuentaValidator.validate(input).isValid)
  }

  test("el saldo depende de la naturaleza del tipo") {
    assertEquals(Contabilidad.saldo(TipoCuenta.Activo, BigDecimal(100), BigDecimal(40)), BigDecimal("60.00"))
    assertEquals(Contabilidad.saldo(TipoCuenta.Ingreso, BigDecimal(0), BigDecimal(250)), BigDecimal("250.00"))
  }

  test("el estado de resultados calcula utilidad") {
    val rows = List(
      BalanceRow("4101", "Ingresos", TipoCuenta.Ingreso, BigDecimal(0), BigDecimal(1000)),
      BalanceRow("5201", "Gastos", TipoCuenta.Gasto, BigDecimal(300), BigDecimal(0))
    )
    val resultado = Contabilidad.estadoResultados(rows)
    assertEquals(resultado.ingresos, BigDecimal("1000.00"))
    assertEquals(resultado.gastos, BigDecimal("300.00"))
    assertEquals(resultado.utilidad, BigDecimal("700.00"))
  }

  test("el balance general cuadra activo = pasivo + capital") {
    val rows = List(
      BalanceRow("1101", "Activo", TipoCuenta.Activo, BigDecimal(5000), BigDecimal(0)),
      BalanceRow("2101", "Pasivo", TipoCuenta.Pasivo, BigDecimal(0), BigDecimal(2000)),
      BalanceRow("3101", "Capital", TipoCuenta.Capital, BigDecimal(0), BigDecimal(3000))
    )
    val balance = Contabilidad.balanceGeneral(rows)
    assertEquals(balance.activo, BigDecimal("5000.00"))
    assertEquals(balance.pasivo, BigDecimal("2000.00"))
    assertEquals(balance.capital, BigDecimal("3000.00"))
    assertEquals(balance.ecuacion, BigDecimal("0.00"))
  }
