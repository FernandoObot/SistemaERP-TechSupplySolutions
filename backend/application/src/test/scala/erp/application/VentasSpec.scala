package erp.application

import cats.syntax.all.*
import erp.application.validation.VentasValidator
import erp.domain.{ClienteId, ProductoId}
import erp.domain.ventas.*

import java.time.LocalDate
import java.util.UUID

class VentasSpec extends munit.FunSuite:

  private val productoId = ProductoId(UUID.randomUUID())
  private val clienteId  = ClienteId(UUID.randomUUID())

  private def detalle(cantidad: Int, precio: BigDecimal, descuento: BigDecimal = 0) =
    DetalleVentaInput(productoId, cantidad, precio, descuento)

  test("los totales calculan subtotal, IVA 16% y total redondeados") {
    val totales = Ventas.calcular(
      List(detalle(2, BigDecimal(100)), detalle(1, BigDecimal(50), BigDecimal(10)))
    )
    assertEquals(totales.subtotal, BigDecimal("240.00"))
    assertEquals(totales.impuestos, BigDecimal("38.40"))
    assertEquals(totales.total, BigDecimal("278.40"))
  }

  test("una cotización válida pasa la validación") {
    val input = CotizacionInput(
      clienteId,
      LocalDate.now().plusDays(7),
      None,
      List(detalle(1, BigDecimal(10)))
    )
    assert(VentasValidator.validarCotizacion(input).isValid)
  }

  test("una cotización vencida es inválida") {
    val input = CotizacionInput(
      clienteId,
      LocalDate.now().minusDays(1),
      None,
      List(detalle(1, BigDecimal(10)))
    )
    assert(VentasValidator.validarCotizacion(input).isInvalid)
  }

  test("un descuento mayor al importe de la línea es inválido") {
    val input = CotizacionInput(
      clienteId,
      LocalDate.now().plusDays(1),
      None,
      List(detalle(1, BigDecimal(10), BigDecimal(20)))
    )
    assert(VentasValidator.validarCotizacion(input).isInvalid)
  }

  test("una cotización sin líneas es inválida") {
    val input = CotizacionInput(clienteId, LocalDate.now().plusDays(1), None, Nil)
    assert(VentasValidator.validarCotizacion(input).isInvalid)
  }

  test("el crédito disponible descuenta saldo y comprometido") {
    assertEquals(
      Ventas.creditoDisponible(BigDecimal(1000), BigDecimal(200), BigDecimal(300)),
      BigDecimal(500)
    )
  }

  test("la vigencia solo acepta fechas de hoy en adelante") {
    val hoy = LocalDate.of(2026, 12, 10)
    assert(Ventas.vigente(hoy, hoy))
    assert(Ventas.vigente(hoy.plusDays(1), hoy))
    assert(!Ventas.vigente(hoy.minusDays(1), hoy))
  }

  test("un pago sin monto positivo es inválido") {
    assert(VentasValidator.validarPago(PagoInput(BigDecimal(0), "EFECTIVO", None)).isInvalid)
    assert(VentasValidator.validarPago(PagoInput(BigDecimal(10), " ", None)).isInvalid)
    assert(VentasValidator.validarPago(PagoInput(BigDecimal(10), "EFECTIVO", None)).isValid)
  }
