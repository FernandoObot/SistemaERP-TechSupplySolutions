package erp.adapters.auth

import cats.effect.IO
import erp.application.UserAdminPort
import erp.application.seguridad.{CrearUsuarioInput, UsuarioCuenta}
import io.circe.{Json, parser}

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}

/** Cliente de la Admin API de Supabase Auth.
  *
  * Usa la `service_role` key (solo backend) para crear/editar usuarios y asignar roles
  * en `app_metadata.role`. Nunca debe exponerse al frontend.
  */
final class SupabaseAdminUserClient(baseUrl: String, serviceRoleKey: String)
    extends UserAdminPort[IO]:

  private lazy val cliente = HttpClient.newHttpClient()

  private def url(path: String): URI =
    URI.create(s"${baseUrl.stripSuffix("/")}/auth/v1$path")

  private def request(path: String): HttpRequest.Builder =
    HttpRequest
      .newBuilder(url(path))
      .header("Authorization", s"Bearer $serviceRoleKey")
      .header("apikey", serviceRoleKey)
      .header("Content-Type", "application/json")

  private def parseUsuario(json: Json): Option[UsuarioCuenta] =
    val cursor = json.hcursor
    for
      id <- cursor.get[String]("id").toOption
      email <- cursor.get[String]("email").toOption
    yield
      val app = cursor.downField("app_metadata")
      val user = cursor.downField("user_metadata")
      val role = app
        .get[String]("role")
        .toOption
        .orElse(user.get[String]("role").toOption)
        .getOrElse("CLIENTE")
      val nombre = user
        .get[String]("nombre")
        .toOption
        .orElse(user.get[String]("name").toOption)
      val creado = cursor.get[String]("created_at").toOption
      val ultimo = cursor.get[String]("last_sign_in_at").toOption
      val baneado = cursor.get[String]("banned_until").toOption
      UsuarioCuenta(id, email, nombre, role.toUpperCase, creado, ultimo, baneado.isEmpty)

  private def mensajeError(body: String, status: Int): String =
    parser
      .parse(body)
      .toOption
      .flatMap { json =>
        val c = json.hcursor
        c.get[String]("msg").toOption
          .orElse(c.get[String]("message").toOption)
          .orElse(c.get[String]("error_description").toOption)
      }
      .getOrElse(s"Supabase Auth respondió HTTP $status")

  def listar: IO[List[UsuarioCuenta]] =
    IO.blocking {
      val request = this.request("/admin/users?page=1&per_page=200").GET().build()
      val response = cliente.send(request, HttpResponse.BodyHandlers.ofString())
      if response.statusCode() != 200 then
        throw new RuntimeException(mensajeError(response.body(), response.statusCode()))
      parser
        .parse(response.body())
        .toOption
        .flatMap(_.hcursor.get[List[Json]]("users").toOption)
        .getOrElse(Nil)
        .flatMap(parseUsuario)
    }

  def crear(input: CrearUsuarioInput): IO[Either[String, UsuarioCuenta]] =
    val payload = Json.obj(
      "email" -> Json.fromString(input.email),
      "password" -> Json.fromString(input.password),
      "email_confirm" -> Json.fromBoolean(true),
      "user_metadata" -> Json.obj(
        "nombre" -> input.nombre.map(Json.fromString).getOrElse(Json.Null)
      ),
      "app_metadata" -> Json.obj("role" -> Json.fromString(input.role))
    )
    IO.blocking {
      val request = this
        .request("/admin/users")
        .POST(HttpRequest.BodyPublishers.ofString(payload.noSpaces))
        .build()
      val response = cliente.send(request, HttpResponse.BodyHandlers.ofString())
      if response.statusCode() / 100 == 2 then
        parser.parse(response.body()).toOption.flatMap(parseUsuario).toRight("Respuesta inválida de Supabase")
      else Left(mensajeError(response.body(), response.statusCode()))
    }.handleErrorWith(e => IO.pure(Left(e.getMessage)))

  def actualizarRol(id: String, role: String): IO[Either[String, UsuarioCuenta]] =
    val payload = Json.obj(
      "app_metadata" -> Json.obj("role" -> Json.fromString(role))
    )
    IO.blocking {
      val request = this
        .request(s"/admin/users/$id")
        .PUT(HttpRequest.BodyPublishers.ofString(payload.noSpaces))
        .build()
      val response = cliente.send(request, HttpResponse.BodyHandlers.ofString())
      if response.statusCode() / 100 == 2 then
        parser.parse(response.body()).toOption.flatMap(parseUsuario).toRight("Respuesta inválida de Supabase")
      else Left(mensajeError(response.body(), response.statusCode()))
    }.handleErrorWith(e => IO.pure(Left(e.getMessage)))

  def eliminar(id: String): IO[Either[String, Unit]] =
    IO.blocking {
      val request = this.request(s"/admin/users/$id").DELETE().build()
      val response = cliente.send(request, HttpResponse.BodyHandlers.ofString())
      if response.statusCode() / 100 == 2 then Right(())
      else Left(mensajeError(response.body(), response.statusCode()))
    }.handleErrorWith(e => IO.pure(Left(e.getMessage)))
