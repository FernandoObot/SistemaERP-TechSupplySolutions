package erp.application

import erp.application.validation.{EmpleadoValidator, NominaValidator}
import erp.domain.maestra.EmpleadoInput
import erp.domain.rrhh.{NominaInput, Rrhh}

class RrhhSpec extends munit.FunSuite:

  private def empleado(salario: BigDecimal = BigDecimal(10000), nombre: String = "Ana") =
    EmpleadoInput(nombre, Some("ana@techsupply.com"), "Contadora", "Finanzas", salario, activo = true)

  test("un empleado válido pasa la validación") {
    assert(EmpleadoValidator.validate(empleado()).isValid)
  }

  test("un salario no positivo es inválido") {
    assert(EmpleadoValidator.validate(empleado(salario = BigDecimal(0))).isInvalid)
  }

  test("un empleado sin nombre es inválido") {
    assert(EmpleadoValidator.validate(empleado(nombre = "  ")).isInvalid)
  }

  test("un periodo de nómina YYYY-MM es válido") {
    assert(NominaValidator.validar(NominaInput("2026-12")).isValid)
  }

  test("un periodo inválido es rechazado") {
    assert(NominaValidator.validar(NominaInput("12-2026")).isInvalid)
    assert(NominaValidator.validar(NominaInput("2026-13")).isInvalid)
  }

  test("el neto es percepciones menos deducciones") {
    assertEquals(Rrhh.neto(BigDecimal(10000), BigDecimal(1500)), BigDecimal("8500.00"))
  }
