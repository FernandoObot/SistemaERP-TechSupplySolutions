export type TipoCuenta = 'ACTIVO' | 'PASIVO' | 'CAPITAL' | 'INGRESO' | 'GASTO';
export type Naturaleza = 'DEUDORA' | 'ACREEDORA';

export interface PlanCuenta {
  id: string;
  codigo: string;
  nombre: string;
  tipo: TipoCuenta;
  naturaleza: Naturaleza;
  nivel: number;
  padreId: string | null;
  activa: boolean;
  version: number;
}

export interface PlanCuentaInput {
  codigo: string;
  nombre: string;
  tipo: TipoCuenta;
  naturaleza: Naturaleza;
  nivel: number;
  padreId: string | null;
  activa: boolean;
}

export interface LineaAsiento {
  id: string;
  cuentaId: string;
  codigo: string;
  nombre: string;
  debe: number;
  haber: number;
  descripcion: string | null;
}

export interface Asiento {
  id: string;
  numero: string;
  fecha: string;
  descripcion: string;
  referencia: string | null;
  origen: string;
  estado: string;
  totalDebe: number;
  totalHaber: number;
  lineas: LineaAsiento[];
}

export interface BalanceRow {
  codigo: string;
  nombre: string;
  tipo: string;
  debe: number;
  haber: number;
  saldo: number;
}

export interface EstadoResultados {
  ingresos: number;
  gastos: number;
  utilidad: number;
}

export interface BalanceGeneral {
  activo: number;
  pasivo: number;
  capital: number;
  ecuacion: number;
}
