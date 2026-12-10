package erp.server

import cats.effect.IO
import erp.adapters.http.*
import erp.application.compras.ComprasService
import erp.application.contabilidad.{ContabilidadService, PlanCuentaService}
import erp.application.inventario.InventarioService
import erp.application.maestra.{AlmacenService, ClienteService, EmpleadoService, ProductoService, ProveedorService}
import erp.application.reporteria.ReporteriaService
import erp.application.rrhh.RrhhService
import erp.application.seguridad.{RolService, UsuarioAdminService}
import erp.application.ventas.VentasService
import sttp.apispec.openapi.circe.yaml.*
import sttp.tapir.docs.openapi.OpenAPIDocsInterpreter

import java.nio.file.{Files, Paths}

/** Genera la copia versionada de OpenAPI sin necesidad de base de datos.
  *
  * Uso: `sbt "server/runMain erp.server.GenerateOpenApi"` desde `backend/`.
  */
object GenerateOpenApi:

  def main(args: Array[String]): Unit =
    val endpoints =
      Health.route.endpoint ::
        (ProductoEndpoints(ProductoService[IO](null)).all ++
          ProveedorEndpoints(ProveedorService[IO](null)).all ++
          AlmacenEndpoints(AlmacenService[IO](null)).all ++
          ComprasEndpoints(ComprasService[IO](null)).all ++
          InventarioEndpoints(InventarioService[IO](null)).all ++
          ClienteEndpoints(ClienteService[IO](null)).all ++
          VentasEndpoints(VentasService[IO](null)).all ++
          PlanCuentaEndpoints(PlanCuentaService[IO](null)).all ++
          ContabilidadEndpoints(ContabilidadService[IO](null)).all ++
          ReporteriaEndpoints(ReporteriaService[IO](null)).all ++
          EmpleadoEndpoints(EmpleadoService[IO](null)).all ++
          RrhhEndpoints(RrhhService[IO](null)).all ++
          SeguridadEndpoints(UsuarioAdminService[IO](null), RolService[IO](null)).all).map(_.endpoint)

    val yaml = OpenAPIDocsInterpreter()
      .toOpenAPI(endpoints, "ERP TechSupply Solutions", "0.3.0")
      .toYaml

    // sbt forkea desde `backend/server`, por lo que `../../` apunta a la raíz del repo.
    val target = Paths.get(args.headOption.getOrElse("../../api/openapi/api.yaml"))
    Files.createDirectories(target.getParent)
    Files.writeString(target, yaml)
    println(s"OpenAPI escrito en ${target.toAbsolutePath} (${endpoints.size} endpoints)")
