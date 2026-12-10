export type TipoMovimiento = 'ENTRADA' | 'SALIDA' | 'AJUSTE';

export interface Movimiento {
  id: string;
  tipo: string;
  productoId: string;
  almacenId: string;
  cantidad: number;
  referencia: string | null;
  motivo: string | null;
  usuarioId: string | null;
  fecha: string;
}

export interface MovimientoInput {
  tipo: TipoMovimiento;
  productoId: string;
  almacenId: string;
  cantidad: number;
  referencia?: string | null;
  motivo?: string | null;
}

export interface StockItem {
  productoId: string;
  sku: string;
  productoNombre: string;
  puntoReorden: number;
  almacenId: string;
  almacenCodigo: string;
  almacenNombre: string;
  cantidad: number;
  reservado: number;
  disponible: number;
  bajoMinimo: boolean;
  actualizadoEn: string;
}

export interface Alerta {
  id: string;
  productoId: string;
  almacenId: string;
  tipo: string;
  mensaje: string;
  atendida: boolean;
  fecha: string;
}

export interface ConteoItemInput {
  productoId: string;
  cantidadFisica: number;
}

export interface ConteoInput {
  almacenId: string;
  observaciones?: string | null;
  items: ConteoItemInput[];
}

export interface ConteoAjuste {
  productoId: string;
  stockAnterior: number;
  cantidadFisica: number;
  diferencia: number;
  ajustado: boolean;
}

export interface Conteo {
  id: string;
  almacenId: string;
  observaciones: string | null;
  fecha: string;
  ajustes: ConteoAjuste[];
}

export interface RotacionItem {
  productoId: string;
  sku: string;
  nombre: string;
  entradas: number;
  salidas: number;
  stockActual: number;
  consumoValor: number;
  claseAbc: string;
}
