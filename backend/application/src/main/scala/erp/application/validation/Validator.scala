package erp.application.validation

import cats.data.{NonEmptyChain, Validated, ValidatedNec}
import cats.syntax.all.*
import erp.domain.compras.{OrdenCompraInput, RecepcionInput}
import erp.domain.contabilidad.{AsientoInput, PlanCuentaInput}
import erp.domain.inventario.{ConteoInput, MovimientoInput, TipoMovimiento}
import erp.domain.maestra.{AlmacenInput, ClienteInput, EmpleadoInput, ProductoInput, ProveedorInput}
import erp.domain.rrhh.NominaInput
import erp.domain.ventas.{CotizacionInput, PagoInput}

final case class ValidationError(code: String, field: String, message: String)

type Result[A] = ValidatedNec[ValidationError, A]

object Validator:
  def invalid(code: String, field: String, message: String): Result[Nothing] =
    Validated.invalid(NonEmptyChain(ValidationError(code, field, message)))

  def nonEmpty(field: String, value: String): Result[String] =
    if value != null && value.trim.nonEmpty then Validated.valid(value)
    else invalid("REQUERIDO", field, "es obligatorio")

  def nonNegative(field: String, value: BigDecimal): Result[BigDecimal] =
    if value >= 0 then Validated.valid(value)
    else invalid("RANGO", field, "debe ser mayor o igual a 0")

  def positiveBigDecimal(field: String, value: BigDecimal): Result[BigDecimal] =
    if value > 0 then Validated.valid(value)
    else invalid("RANGO", field, "debe ser mayor que 0")

  def nonNegativeInt(field: String, value: Int): Result[Int] =
    if value >= 0 then Validated.valid(value)
    else invalid("RANGO", field, "debe ser mayor o igual a 0")

  def positiveInt(field: String, value: Int): Result[Int] =
    if value > 0 then Validated.valid(value)
    else invalid("RANGO", field, "debe ser mayor que 0")

  def nonZeroInt(field: String, value: Int): Result[Int] =
    if value != 0 then Validated.valid(value)
    else invalid("RANGO", field, "no puede ser 0")

  def inRange(field: String, value: Int, min: Int, max: Int): Result[Int] =
    if value >= min && value <= max then Validated.valid(value)
    else invalid("RANGO", field, s"debe estar entre $min y $max")

object ProductoValidator:
  import Validator.*

  def validate(input: ProductoInput): Result[ProductoInput] =
    (
      nonEmpty("sku", input.sku),
      nonEmpty("nombre", input.nombre),
      nonEmpty("categoria", input.categoria),
      nonEmpty("linea", input.linea),
      nonNegative("precio", input.precio),
      nonNegativeInt("puntoReorden", input.puntoReorden)
    ).mapN((_, _, _, _, _, _) => input)

object ProveedorValidator:
  import Validator.*

  def validate(input: ProveedorInput): Result[ProveedorInput] =
    (
      nonEmpty("nombre", input.nombre),
      input.evaluacion match
        case Some(v) => inRange("evaluacion", v, 1, 5).map(Some(_))
        case None    => Validated.valid(None)
    ).mapN((_, _) => input)

object AlmacenValidator:
  import Validator.*

  def validate(input: AlmacenInput): Result[AlmacenInput] =
    (
      nonEmpty("codigo", input.codigo),
      nonEmpty("nombre", input.nombre),
      nonNegativeInt("capacidad", input.capacidad)
    ).mapN((_, _, _) => input)

object ClienteValidator:
  import Validator.*

  private def validarEmail(value: Option[String]): Result[Option[String]] =
    value.map(_.trim).filter(_.nonEmpty) match
      case None => Validated.valid(None)
      case Some(email) =>
        if email.contains("@") && email.contains(".") then Validated.valid(Some(email))
        else invalid("FORMATO", "email", "no es un correo válido")

  def validate(input: ClienteInput): Result[ClienteInput] =
    (
      nonEmpty("nombre", input.nombre),
      nonNegative("limiteCredito", input.limiteCredito),
      validarEmail(input.email)
    ).mapN((_, _, _) => input)

object ComprasValidator:
  import Validator.*

  def validarOrden(input: OrdenCompraInput): Result[OrdenCompraInput] =
    if input.detalles.isEmpty then
      invalid("REQUERIDO", "detalles", "debe incluir al menos una línea")
    else
      input.detalles.zipWithIndex
        .traverse { case (d, i) =>
          (
            positiveInt(s"detalles[$i].cantidad", d.cantidad),
            nonNegative(s"detalles[$i].precioUnitario", d.precioUnitario)
          ).mapN((_, _) => ())
        }
        .map(_ => input)

  def validarRecepcion(input: RecepcionInput): Result[RecepcionInput] =
    if input.detalles.isEmpty then
      invalid("REQUERIDO", "detalles", "debe incluir al menos una línea recibida")
    else
      input.detalles.zipWithIndex
        .traverse { case (d, i) =>
          positiveInt(s"detalles[$i].cantidadRecibida", d.cantidadRecibida).map(_ => ())
        }
        .map(_ => input)

object InventarioValidator:
  import Validator.*

  def validarMovimiento(input: MovimientoInput): Result[MovimientoInput] =
    val cantidad =
      input.tipo match
        case TipoMovimiento.Ajuste => nonZeroInt("cantidad", input.cantidad)
        case _                     => positiveInt("cantidad", input.cantidad)
    val motivo =
      input.tipo match
        case TipoMovimiento.Ajuste =>
          input.motivo.filter(_.trim.nonEmpty) match
            case Some(_) => Validated.valid(input)
            case None    => invalid("REQUERIDO", "motivo", "es obligatorio para un ajuste")
        case _ => Validated.valid(input)
    (cantidad, motivo).mapN((_, _) => input)

  def validarConteo(input: ConteoInput): Result[ConteoInput] =
    if input.items.isEmpty then
      invalid("REQUERIDO", "items", "el conteo debe incluir al menos un producto")
    else
      input.items.zipWithIndex
        .traverse { case (item, i) =>
          nonNegativeInt(s"items[$i].cantidadFisica", item.cantidadFisica).map(_ => ())
        }
        .map(_ => input)

object VentasValidator:
  import Validator.*

  def validarCotizacion(input: CotizacionInput, hoy: java.time.LocalDate = java.time.LocalDate.now()): Result[CotizacionInput] =
    if input.detalles.isEmpty then
      invalid("REQUERIDO", "detalles", "debe incluir al menos una línea")
    else if input.vigencia.isBefore(hoy) then
      invalid("RANGO", "vigencia", "no puede ser anterior a hoy")
    else
      input.detalles.zipWithIndex
        .traverse { case (d, i) =>
          val descuentoValido =
            if d.descuento >= 0 && d.descuento <= BigDecimal(d.cantidad) * d.precioUnitario then
              Validated.valid(d.descuento)
            else
              invalid(
                "RANGO",
                s"detalles[$i].descuento",
                "debe estar entre 0 y cantidad × precio"
              )
          (
            positiveInt(s"detalles[$i].cantidad", d.cantidad),
            nonNegative(s"detalles[$i].precioUnitario", d.precioUnitario),
            descuentoValido
          ).mapN((_, _, _) => ())
        }
        .map(_ => input)

  def validarPago(input: PagoInput): Result[PagoInput] =
    (
      positiveBigDecimal("monto", input.monto),
      nonEmpty("medio", input.medio)
    ).mapN((_, _) => input)


object PlanCuentaValidator:
  import Validator.*

  def validate(input: PlanCuentaInput): Result[PlanCuentaInput] =
    (
      nonEmpty("codigo", input.codigo),
      nonEmpty("nombre", input.nombre),
      positiveInt("nivel", input.nivel)
    ).mapN((_, _, _) => input)

object AsientoValidator:
  import Validator.*

  private def validarLinea(linea: erp.domain.contabilidad.LineaAsientoInput, i: Int) =
    val lado =
      if (linea.debe > 0) != (linea.haber > 0) then Validated.valid(())
      else invalid("REGLA", s"lineas[$i]", "cada línea debe tener solo debe o solo haber")
    (
      nonNegative(s"lineas[$i].debe", linea.debe),
      nonNegative(s"lineas[$i].haber", linea.haber),
      lado
    ).mapN((_, _, _) => ())

  def validar(input: AsientoInput): Result[AsientoInput] =
    val base = nonEmpty("descripcion", input.descripcion)
    val lineas =
      if input.lineas.size < 2 then invalid("REQUERIDO", "lineas", "se requieren al menos 2 líneas")
      else input.lineas.zipWithIndex.traverse { case (l, i) => validarLinea(l, i) }.map(_ => ())
    val totalDebe = input.lineas.map(_.debe).sum
    val totalHaber = input.lineas.map(_.haber).sum
    val cuadre =
      if totalDebe == totalHaber && totalDebe > 0 then Validated.valid(())
      else invalid("CUADRE", "lineas", s"debe=$totalDebe, haber=$totalHaber (deben coincidir y ser > 0)")
    (base, lineas, cuadre).mapN((_, _, _) => input)


object EmpleadoValidator:
  import Validator.*

  private def validarEmail(value: Option[String]): Result[Option[String]] =
    value.map(_.trim).filter(_.nonEmpty) match
      case None => Validated.valid(None)
      case Some(email) =>
        if email.contains("@") && email.contains(".") then Validated.valid(Some(email))
        else invalid("FORMATO", "email", "no es un correo válido")

  def validate(input: EmpleadoInput): Result[EmpleadoInput] =
    (
      nonEmpty("nombre", input.nombre),
      nonEmpty("puesto", input.puesto),
      nonEmpty("departamento", input.departamento),
      positiveBigDecimal("salario", input.salario),
      validarEmail(input.email)
    ).mapN((_, _, _, _, _) => input)

object NominaValidator:
  import Validator.*

  private val formatoPeriodo = "^\\d{4}-(0[1-9]|1[0-2])$".r

  def validar(input: NominaInput): Result[NominaInput] =
    formatoPeriodo.matches(input.periodo.trim) match
      case true  => Validated.valid(input)
      case false => invalid("FORMATO", "periodo", "use el formato YYYY-MM")
