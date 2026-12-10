package erp.application.reporteria

import erp.application.ReporteriaRepository
import erp.domain.reporteria.*

import java.time.Instant

final class ReporteriaService[F[_]](repo: ReporteriaRepository[F]):

  def dashboard: F[DashboardResumen] =
    repo.dashboard

  def ventasPorCliente(desde: Instant, hasta: Instant): F[List[VentasPorCliente]] =
    repo.ventasPorCliente(desde, hasta)

  def ventasPorLinea(desde: Instant, hasta: Instant): F[List[VentasPorLinea]] =
    repo.ventasPorLinea(desde, hasta)

  def topProductos(desde: Instant, hasta: Instant): F[List[TopProducto]] =
    repo.topProductos(desde, hasta)

  def cartera: F[List[CarteraItem]] =
    repo.cartera
