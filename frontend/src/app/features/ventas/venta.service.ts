import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Page } from '../../core/models/page.model';
import {
  Cotizacion,
  CotizacionInput,
  CuentaPorCobrar,
  Factura,
  OrdenVenta,
  Pago,
  PagoInput,
} from './venta.model';

@Injectable({ providedIn: 'root' })
export class VentaService {
  private readonly api = inject(ApiService);

  listCotizaciones(page = 0, size = 50): Observable<Page<Cotizacion>> {
    return this.api.get<Page<Cotizacion>>(`/cotizaciones?page=${page}&size=${size}`);
  }

  createCotizacion(input: CotizacionInput): Observable<Cotizacion> {
    return this.api.post<Cotizacion>('/cotizaciones', input);
  }

  convertirCotizacion(id: string, almacenId: string): Observable<OrdenVenta> {
    return this.api.post<OrdenVenta>(`/cotizaciones/${id}/convertir`, { almacenId });
  }

  listOrdenes(page = 0, size = 50): Observable<Page<OrdenVenta>> {
    return this.api.get<Page<OrdenVenta>>(`/ordenes-venta?page=${page}&size=${size}`);
  }

  confirmarOrden(id: string): Observable<OrdenVenta> {
    return this.api.post<OrdenVenta>(`/ordenes-venta/${id}/confirmar`, {});
  }

  facturarOrden(id: string): Observable<Factura> {
    return this.api.post<Factura>(`/ordenes-venta/${id}/facturar`, {});
  }

  listFacturas(page = 0, size = 50): Observable<Page<Factura>> {
    return this.api.get<Page<Factura>>(`/facturas?page=${page}&size=${size}`);
  }

  listCuentas(page = 0, size = 50): Observable<Page<CuentaPorCobrar>> {
    return this.api.get<Page<CuentaPorCobrar>>(`/cuentas-por-cobrar?page=${page}&size=${size}`);
  }

  registrarPago(cuentaId: string, input: PagoInput): Observable<Pago> {
    return this.api.post<Pago>(`/cuentas-por-cobrar/${cuentaId}/pagos`, input);
  }
}
