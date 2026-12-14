package erp.adapters.persistence

import cats.effect.IO
import cats.syntax.all.*
import skunk.*
import skunk.codec.all.*
import skunk.implicits.*

import java.util.UUID

/** Escribe asientos automáticos usando la misma sesión/transacción del caso de uso.
  *
  * Las cuentas se referencian por código del plan de cuentas base
  * (1102 Bancos, 1201 CxC, 1301 Inventario, 2101 CxP, 2102 IVA, 4101 Ingresos...).
  */
object AsientoWriter:

  final case class Linea(
      codigo: String,
      debe: BigDecimal,
      haber: BigDecimal,
      descripcion: Option[String]
  )

  private val selectCuenta: Query[String, UUID] =
    sql"select id from public.plan_cuentas where codigo = $text and activa".query(uuid)

  private val insertAsiento: Query[(String, Option[String], String), UUID] =
    sql"""
      insert into public.asientos (descripcion, referencia, origen)
      values ($text, ${text.opt}, $text)
      returning id
    """.query(uuid)

  private val insertLinea: Command[(UUID, UUID, BigDecimal, BigDecimal, Option[String])] =
    sql"""
      insert into public.lineas_asiento (asiento_id, cuenta_id, debe, haber, descripcion)
      values ($uuid, $uuid, $numeric, $numeric, ${text.opt})
    """.command

  def registrar(
      s: Session[IO],
      origen: String,
      referencia: String,
      descripcion: String,
      lineas: List[Linea]
  ): IO[UUID] =
    val totalDebe = lineas.map(_.debe).sum
    val totalHaber = lineas.map(_.haber).sum
    if totalDebe != totalHaber then
      IO.raiseError(
        new RuntimeException(
          s"Asiento descuadrado ($referencia): debe=$totalDebe, haber=$totalHaber"
        )
      )
    else
      lineas.traverse(l => s.option(selectCuenta)(l.codigo).map(id => (l, id))).flatMap { resueltas =>
        val faltantes = resueltas.collect { case (l, None) => l.codigo }
        if faltantes.nonEmpty then
          IO.raiseError(
            new RuntimeException(
              s"No existen cuentas contables activas para: ${faltantes.mkString(", ")}"
            )
          )
        else
          for
            asientoId <- s.unique(insertAsiento)((descripcion, Some(referencia), origen))
            _ <- resueltas.traverse {
              case (linea, Some(cuentaId)) =>
                s.execute(insertLinea)(
                  (asientoId, cuentaId, linea.debe, linea.haber, linea.descripcion)
                )
              case (_, None) => IO.unit
            }.void
          yield asientoId
      }
