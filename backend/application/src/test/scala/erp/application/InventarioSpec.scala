package erp.application

import cats.syntax.all.*
import erp.application.validation.InventarioValidator
import erp.domain.{AlmacenId, ProductoId}
import erp.domain.inventario.*

import java.util.UUID

class InventarioSpec extends munit.FunSuite:

  private val productoId = ProductoId(UUID.randomUUID())
  private val almacenId  = AlmacenId(UUID.randomUUID())

  private def movimiento(
      tipo: TipoMovimiento,
      cantidad: Int,
      motivo: Option[String] = None
  ): MovimientoInput =
    MovimientoInput(tipo, productoId, almacenId, cantidad, None, motivo)

  test("una salida con cantidad positiva es válida") {
    assert(InventarioValidator.validarMovimiento(movimiento(TipoMovimiento.Salida, 3)).isValid)
  }

  test("una entrada con cantidad cero es inválida") {
    assert(InventarioValidator.validarMovimiento(movimiento(TipoMovimiento.Entrada, 0)).isInvalid)
  }

  test("un ajuste sin motivo es inválido") {
    val result = InventarioValidator.validarMovimiento(movimiento(TipoMovimiento.Ajuste, -2))
    assert(result.isInvalid)
    assertEquals(result.swap.toOption.map(_.toList.map(_.field)), Some(List("motivo")))
  }

  test("un ajuste con motivo y diferencia no nula es válido") {
    assert(
      InventarioValidator.validarMovimiento(
        movimiento(TipoMovimiento.Ajuste, -2, Some("Merma detectada"))
      ).isValid
    )
  }

  test("un ajuste con diferencia cero es inválido") {
    assert(
      InventarioValidator.validarMovimiento(
        movimiento(TipoMovimiento.Ajuste, 0, Some("Sin diferencia"))
      ).isInvalid
    )
  }

  test("un conteo sin items es inválido") {
    assert(InventarioValidator.validarConteo(ConteoInput(almacenId, None, Nil)).isInvalid)
  }

  test("un conteo con cantidad física negativa es inválido") {
    val input = ConteoInput(
      almacenId,
      None,
      List(ConteoItemInput(productoId, -1))
    )
    assert(InventarioValidator.validarConteo(input).isInvalid)
  }

  test("la diferencia se calcula como físico menos sistema") {
    assertEquals(Inventario.diferencia(stockAnterior = 10, cantidadFisica = 7), -3)
    assertEquals(Inventario.diferencia(stockAnterior = 4, cantidadFisica = 9), 5)
  }

  test("la clasificación ABC aplica Pareto 80/95 por consumo acumulado") {
    def item(sku: String, consumo: BigDecimal): RotacionItem =
      RotacionItem(productoId, sku, sku, 0L, 0L, 0L, consumo, "")

    val clasificados = Inventario.clasificarAbc(
      List(item("C", 10), item("A", 70), item("B", 20))
    )

    assertEquals(clasificados.map(_.sku), List("A", "B", "C"))
    assertEquals(clasificados.map(_.claseAbc), List("A", "B", "C"))
  }
