export interface UsuarioCuenta {
  id: string;
  email: string;
  nombre: string | null;
  role: string;
  creadoEn: string | null;
  ultimoAcceso: string | null;
  activo: boolean;
}

export interface CrearUsuarioInput {
  email: string;
  password: string;
  nombre: string | null;
  role: string;
}

export interface Rol {
  id: string;
  nombre: string;
  descripcion: string | null;
  activo: boolean;
}

export interface RolInput {
  nombre: string;
  descripcion: string | null;
}
