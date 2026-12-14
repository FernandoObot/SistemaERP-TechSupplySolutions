package erp.server

import cats.effect.{IO, IOApp}
import erp.adapters.auth.SupabaseAdminUserClient
import erp.adapters.http.{AuthMiddleware, HttpApi}
import erp.adapters.persistence.{
  AlmacenRepository,
  ClienteRepositorySkunk,
  ComprasRepositorySkunk,
  ContabilidadRepositorySkunk,
  DbConfig,
  DbPool,
  EmpleadoRepositorySkunk,
  InventarioRepositorySkunk,
  PlanCuentaRepositorySkunk,
  ProductoRepository,
  ProveedorRepository,
  ReporteriaRepositorySkunk,
  RrhhRepositorySkunk,
  RolRepositorySkunk,
  VentasRepositorySkunk
}
import erp.application.compras.ComprasService
import erp.application.contabilidad.{ContabilidadService, PlanCuentaService}
import erp.application.inventario.InventarioService
import erp.application.maestra.{AlmacenService, ClienteService, EmpleadoService, ProductoService, ProveedorService}
import erp.application.reporteria.ReporteriaService
import erp.application.rrhh.RrhhService
import erp.application.seguridad.{RolService, UsuarioAdminService}
import erp.application.ventas.VentasService
import erp.infrastructure.AppConfig
import org.http4s.ember.server.EmberServerBuilder

object Main extends IOApp.Simple:

  def run: IO[Unit] =
    val config = AppConfig.load
    DbConfig.fromUri(config.databaseUrl) match
      case Left(error) =>
        IO.raiseError(new RuntimeException(s"Configuración de base de datos inválida: $error"))
      case Right(dbConfig) =>
        DbPool.create(dbConfig).use { db =>
          val api = HttpApi(
            ProductoService(ProductoRepository(db)),
            ProveedorService(ProveedorRepository(db)),
            AlmacenService(AlmacenRepository(db)),
            ComprasService(ComprasRepositorySkunk(db)),
            InventarioService(InventarioRepositorySkunk(db)),
            ClienteService(ClienteRepositorySkunk(db)),
            VentasService(VentasRepositorySkunk(db)),
            PlanCuentaService(PlanCuentaRepositorySkunk(db)),
            ContabilidadService(ContabilidadRepositorySkunk(db)),
            ReporteriaService(ReporteriaRepositorySkunk(db)),
            EmpleadoService(EmpleadoRepositorySkunk(db)),
            RrhhService(RrhhRepositorySkunk(db)),
            UsuarioAdminService(
              SupabaseAdminUserClient(config.supabaseUrl, config.supabaseServiceRoleKey)
            ),
            RolService(RolRepositorySkunk(db))
          )
          val app = AuthMiddleware(
            api.routes,
            config.authRequired,
            config.supabaseUrl,
            config.supabaseAnonKey
          )
          EmberServerBuilder
            .default[IO]
            .withHttpApp(app)
            .build
            .useForever
        }
