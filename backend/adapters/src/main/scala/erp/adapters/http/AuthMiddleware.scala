package erp.adapters.http

import cats.data.Kleisli
import cats.effect.IO
import io.circe.parser.parse
import org.http4s.*
import org.http4s.headers.`Content-Type`
import org.typelevel.ci.CIString

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}

/** Middleware de seguridad (opt-in con `AUTH_REQUIRED=true`).
  *
  * Valida el JWT contra Supabase Auth (`/auth/v1/user`) y aplica RBAC básico por
  * prefijo de ruta para operaciones de escritura. Si `AUTH_REQUIRED` no está activo,
  * la API funciona como en la demo (sin token).
  */
object AuthMiddleware:

  private final case class Usuario(id: String, email: String, role: String)

  private lazy val cliente = HttpClient.newHttpClient()

  def apply(
      app: HttpApp[IO],
      authRequired: Boolean,
      supabaseUrl: String,
      supabaseAnonKey: String
  ): HttpApp[IO] =
    Kleisli { req =>
      val path = req.uri.path.renderString
      val publica =
        req.method == Method.OPTIONS ||
          path == "/health" ||
          path.startsWith("/docs") ||
          path.startsWith("/api/v1/auth")
      val admin = esRutaAdmin(path)

      if publica || (!authRequired && !admin) then app.run(req)
      else
        tokenDe(req) match
          case None =>
            IO.pure(error(Status.Unauthorized, "NO_AUTENTICADO", "Falta el token Bearer"))
          case Some(token) =>
            if supabaseUrl.isBlank || supabaseAnonKey.isBlank then
              IO.pure(
                error(
                  Status.ServiceUnavailable,
                  "AUTH_NO_CONFIGURADA",
                  "Configura SUPABASE_URL y SUPABASE_ANON_KEY para usar autenticación"
                )
              )
            else
              validar(token, supabaseUrl, supabaseAnonKey).flatMap {
                case Left(status) =>
                  IO.pure(
                    error(
                      Status.Unauthorized,
                      "TOKEN_INVALIDO",
                      s"No se pudo validar la sesión (Supabase $status)"
                    )
                  )
                case Right(usuario) =>
                  val requeridos = rolesRequeridos(req.method, path)
                  if requeridos.isEmpty || requeridos.contains(usuario.role.toUpperCase) then
                    app.run(req)
                  else
                    IO.pure(
                      error(
                        Status.Forbidden,
                        "SIN_PERMISO",
                        s"El rol ${usuario.role} no puede realizar esta operación"
                      )
                    )
              }
    }

  private def tokenDe(req: Request[IO]): Option[String] =
    req.headers.headers
      .find(_.name == CIString("Authorization"))
      .map(_.value)
      .flatMap { value =>
        val token =
          if value.toLowerCase.startsWith("bearer ") then value.substring(7).trim else ""
        Option.when(token.nonEmpty)(token)
      }

  private def validar(
      token: String,
      supabaseUrl: String,
      supabaseAnonKey: String
  ): IO[Either[Int, Usuario]] =
    IO.blocking {
      val request = HttpRequest
        .newBuilder(URI.create(s"${supabaseUrl.stripSuffix("/")}/auth/v1/user"))
        .header("Authorization", s"Bearer $token")
        .header("apikey", supabaseAnonKey)
        .GET()
        .build()

      val response = cliente.send(request, HttpResponse.BodyHandlers.ofString())
      if response.statusCode() != 200 then Left(response.statusCode())
      else
        parse(response.body()).toOption
          .flatMap { json =>
            val cursor = json.hcursor
            for
              id <- cursor.get[String]("id").toOption
              email <- cursor.get[String]("email").toOption
            yield
              val role = cursor
                .downField("app_metadata")
                .get[String]("role")
                .toOption
                .orElse(cursor.downField("user_metadata").get[String]("role").toOption)
                .getOrElse("CLIENTE")
              Usuario(id, email, role)
          }
          .toRight(401)
    }

  private def esRutaAdmin(path: String): Boolean =
    path.startsWith("/api/v1/usuarios") || path.startsWith("/api/v1/roles")

  private def rolesRequeridos(method: Method, path: String): Set[String] =
    if esRutaAdmin(path) then Set("ADMIN")
    else if method == Method.GET || method == Method.HEAD then Set.empty
    else if path.startsWith("/api/v1/empleados") ||
      path.startsWith("/api/v1/nominas") ||
      path.startsWith("/api/v1/rrhh")
    then Set("RRHH", "ADMIN")
    else if path.startsWith("/api/v1/plan-cuentas") ||
      path.startsWith("/api/v1/asientos") ||
      path.startsWith("/api/v1/contabilidad")
    then Set("CONTADOR", "ADMIN")
    else if path.startsWith("/api/v1/inventario") || path.startsWith("/api/v1/almacenes") then
      Set("ALMACEN", "ADMIN")
    else if path.startsWith("/api/v1/cotizaciones") ||
      path.startsWith("/api/v1/ordenes-venta") ||
      path.startsWith("/api/v1/clientes") ||
      path.startsWith("/api/v1/facturas") ||
      path.startsWith("/api/v1/cuentas-por-cobrar")
    then Set("VENDEDOR", "ADMIN")
    else if path.startsWith("/api/v1/ordenes-compra") then
      if path.contains("/recepciones") then Set("ALMACEN", "COMPRADOR", "ADMIN")
      else Set("COMPRADOR", "ADMIN")
    else if path.startsWith("/api/v1/proveedores") then
      Set("COMPRADOR", "ADMIN")
    else Set.empty

  private def error(status: Status, code: String, message: String): Response[IO] =
    val body = s"""{"code":"$code","message":"$message","details":[],"traceId":""}"""
    Response[IO](status)
      .withEntity(body)
      .withContentType(`Content-Type`(MediaType.application.json))
