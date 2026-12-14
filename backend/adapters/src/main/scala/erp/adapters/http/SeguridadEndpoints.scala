package erp.adapters.http

import cats.effect.IO
import erp.application.seguridad.{RolService, UsuarioAdminService}
import erp.domain.DomainError
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

final class SeguridadEndpoints(
    usuarios: UsuarioAdminService[IO],
    roles: RolService[IO]
):

  private val base = endpoint.in("api" / "v1").errorOut(ApiErrors.output)

  private def toFailure(e: DomainError): ApiErrors.Failure =
    e match
      case DomainError.NotFound(_, _)      => ApiErrors.notFound(e.message)
      case DomainError.Validation(details) => ApiErrors.validation(details)
      case DomainError.Business(message)   => ApiErrors.business(message)
      case DomainError.Conflict(message)   => ApiErrors.conflict(message)

  // ---------------------------------------------------------------------------
  // Usuarios (Supabase Auth Admin)
  // ---------------------------------------------------------------------------

  private val usuariosBase = base.in("usuarios")

  val listarUsuarios: ServerEndpoint[Any, IO] =
    usuariosBase.get
      .out(jsonBody[List[UsuarioCuentaDto]])
      .serverLogicSuccess[IO] { _ =>
        usuarios.listar.map(_.map(UsuarioCuentaDto.from))
      }

  val crearUsuario: ServerEndpoint[Any, IO] =
    usuariosBase.post
      .in(jsonBody[CrearUsuarioInputDto])
      .out(jsonBody[UsuarioCuentaDto])
      .serverLogic[IO] { input =>
        usuarios.crear(input.toDomain).map {
          case Right(u)  => Right(UsuarioCuentaDto.from(u))
          case Left(err) => Left(toFailure(err))
        }
      }

  val actualizarRol: ServerEndpoint[Any, IO] =
    usuariosBase.put
      .in(path[String]("id") / "rol")
      .in(jsonBody[ActualizarRolInputDto])
      .out(jsonBody[UsuarioCuentaDto])
      .serverLogic[IO] { case (id, input) =>
        usuarios.actualizarRol(id, input.role).map {
          case Right(u)  => Right(UsuarioCuentaDto.from(u))
          case Left(err) => Left(toFailure(err))
        }
      }

  val eliminarUsuario: ServerEndpoint[Any, IO] =
    usuariosBase.delete
      .in(path[String]("id"))
      .out(statusCode(StatusCode.NoContent))
      .serverLogic[IO] { id =>
        usuarios.eliminar(id).map {
          case Right(_)  => Right(())
          case Left(err) => Left(toFailure(err))
        }
      }

  // ---------------------------------------------------------------------------
  // Roles
  // ---------------------------------------------------------------------------

  private val rolesBase = base.in("roles")

  val listarRoles: ServerEndpoint[Any, IO] =
    rolesBase.get
      .out(jsonBody[List[RolDto]])
      .serverLogicSuccess[IO] { _ =>
        roles.listar.map(_.map(RolDto.from))
      }

  val crearRol: ServerEndpoint[Any, IO] =
    rolesBase.post
      .in(jsonBody[RolInputDto])
      .out(jsonBody[RolDto])
      .serverLogic[IO] { input =>
        roles.crear(input.toDomain).map {
          case Right(r)  => Right(RolDto.from(r))
          case Left(err) => Left(toFailure(err))
        }
      }

  val all: List[ServerEndpoint[Any, IO]] =
    List(
      listarUsuarios,
      crearUsuario,
      actualizarRol,
      eliminarUsuario,
      listarRoles,
      crearRol
    )
