export interface DetalleVenta {
  id: string;
  productoId: string;
  cantidad: number;
  precioUnitario: number;
  descuento: number;
  subtotal: number;
}

export interface DetalleVentaInput {
  productoId: string;
  cantidad: number;
  precioUnitario: number;
  descuento: number;
}

export interface Cotizacion {
  id: string;
  folio: string;
  clienteId: string;
  fecha: string;
  vigencia: string;
  estado: string;
  subtotal: number;
  impuestos: number;
  total: number;
  observaciones: string | null;
  version: number;
  detalles: DetalleVenta[];
}

export interface CotizacionInput {
  clienteId: string;
  vigencia: string;
  observaciones: string | null;
  detalles: DetalleVentaInput[];
}

export interface OrdenVenta {
  id: string;
  folio: string;
  clienteId: string;
  cotizacionId: string | null;
  almacenId: string;
  fecha: string;
  estado: string;
  subtotal: number;
  impuestos: number;
  total: number;
  observaciones: string | null;
  version: number;
  detalles: DetalleVenta[];
}

export interface Factura {
  id: string;
  folio: string;
  ordenVentaId: string;
  clienteId: string;
  fecha: string;
  subtotal: number;
  impuestos: number;
  total: number;
  estado: string;
  version: number;
}

export interface CuentaPorCobrar {
  id: string;
  facturaId: string;
  clienteId: string;
  monto: number;
  saldo: number;
  estado: string;
  fechaVencimiento: string | null;
}

export interface PagoInput {
  monto: number;
  medio: string;
  referencia: string | null;
}

export interface Pago {
  id: string;
  cuentaId: string;
  monto: number;
  fecha: string;
  medio: string;
  referencia: string | null;
}
