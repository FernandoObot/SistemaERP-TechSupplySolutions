package erp.application.seguridad

import cats.Applicative
import cats.syntax.all.*
import erp.application.{RolRepository, UserAdminPort}
import erp.domain.DomainError
import erp.domain.seguridad.{Rol, RolInput}

final case class UsuarioCuenta(
    id: String,
    email: String,
    nombre: Option[String],
    role: String,
    creadoEn: Option[String],
    ultimoAcceso: Option[String],
    activo: Boolean
)

final case class CrearUsuarioInput(
    email: String,
    password: String,
    nombre: Option[String],
    role: String
)

final class UsuarioAdminService[F[_]: Applicative](port: UserAdminPort[F]):

  def listar: F[List[UsuarioCuenta]] =
    port.listar

  def crear(input: CrearUsuarioInput): F[Either[DomainError, UsuarioCuenta]] =
    if !input.email.contains("@") || !input.email.contains(".") then
      Applicative[F].pure(Left(DomainError.Validation(List("email: no es un correo válido"))))
    else if input.password.length < 6 then
      Applicative[F].pure(Left(DomainError.Validation(List("password: mínimo 6 caracteres"))))
    else if input.role.trim.isEmpty then
      Applicative[F].pure(Left(DomainError.Validation(List("role: es obligatorio"))))
    else
      port.crear(input.copy(email = input.email.trim, role = input.role.trim.toUpperCase))
        .map(_.left.map(DomainError.Business.apply))

  def actualizarRol(id: String, role: String): F[Either[DomainError, UsuarioCuenta]] =
    if role.trim.isEmpty then
      Applicative[F].pure(Left(DomainError.Validation(List("role: es obligatorio"))))
    else
      port.actualizarRol(id, role.trim.toUpperCase)
        .map(_.left.map(DomainError.Business.apply))

  def eliminar(id: String): F[Either[DomainError, Unit]] =
    port.eliminar(id).map(_.left.map(DomainError.Business.apply))

final class RolService[F[_]: Applicative](repo: RolRepository[F]):

  def listar: F[List[Rol]] =
    repo.listar

  def crear(input: RolInput): F[Either[DomainError, Rol]] =
    if input.nombre.trim.isEmpty then
      Applicative[F].pure(Left(DomainError.Validation(List("nombre: es obligatorio"))))
    else
      repo.crear(RolInput(input.nombre.trim.toUpperCase, input.descripcion.map(_.trim).filter(_.nonEmpty)))
