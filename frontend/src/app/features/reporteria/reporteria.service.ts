import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import {
  CarteraItem,
  DashboardResumen,
  TopProducto,
  VentasPorCliente,
  VentasPorLinea,
} from './reporteria.model';

@Injectable({ providedIn: 'root' })
export class ReporteriaService {
  private readonly api = inject(ApiService);

  dashboard(): Observable<DashboardResumen> {
    return this.api.get<DashboardResumen>('/reportes/dashboard');
  }

  ventasPorCliente(desde = '', hasta = ''): Observable<VentasPorCliente[]> {
    return this.api.get<VentasPorCliente[]>(
      `/reportes/ventas-por-cliente?${this.rango(desde, hasta)}`,
    );
  }

  ventasPorLinea(desde = '', hasta = ''): Observable<VentasPorLinea[]> {
    return this.api.get<VentasPorLinea[]>(
      `/reportes/ventas-por-linea?${this.rango(desde, hasta)}`,
    );
  }

  topProductos(desde = '', hasta = ''): Observable<TopProducto[]> {
    return this.api.get<TopProducto[]>(`/reportes/top-productos?${this.rango(desde, hasta)}`);
  }

  cartera(): Observable<CarteraItem[]> {
    return this.api.get<CarteraItem[]>('/reportes/cartera');
  }

  private rango(desde: string, hasta: string): string {
    const params = new URLSearchParams();
    if (desde) params.set('desde', desde);
    if (hasta) params.set('hasta', hasta);
    return params.toString();
  }
}
