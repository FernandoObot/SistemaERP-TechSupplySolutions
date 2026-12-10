export interface DashboardResumen {
  ventasHoy: number;
  ventasMes: number;
  productosStockBajo: number;
  ordenesCompraPendientes: number;
  cuentasPorCobrar: number;
  facturasMes: number;
}

export interface VentasPorCliente {
  clienteId: string;
  cliente: string;
  facturas: number;
  total: number;
}

export interface VentasPorLinea {
  linea: string;
  cantidad: number;
  total: number;
}

export interface TopProducto {
  productoId: string;
  sku: string;
  nombre: string;
  cantidad: number;
  total: number;
}

export interface CarteraItem {
  factura: string;
  cliente: string;
  monto: number;
  saldo: number;
  vencimiento: string | null;
  estado: string;
  diasVencido: number;
}
