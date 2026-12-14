export interface Cliente {
  id: string;
  nombre: string;
  contacto: string | null;
  email: string | null;
  telefono: string | null;
  direccion: string | null;
  limiteCredito: number;
  saldo: number;
  zonaEntrega: string | null;
  activo: boolean;
  version: number;
}

export interface ClienteInput {
  nombre: string;
  contacto: string | null;
  email: string | null;
  telefono: string | null;
  direccion: string | null;
  limiteCredito: number;
  zonaEntrega: string | null;
  activo: boolean;
}
