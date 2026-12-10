import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Page } from '../../core/models/page.model';
import {
  Alerta,
  Conteo,
  ConteoInput,
  Movimiento,
  MovimientoInput,
  RotacionItem,
  StockItem,
} from './inventario.model';

@Injectable({ providedIn: 'root' })
export class InventarioService {
  private readonly api = inject(ApiService);

  listStock(q = '', productoId = '', almacenId = '', page = 0, size = 100): Observable<Page<StockItem>> {
    const params = new URLSearchParams({ page: `${page}`, size: `${size}` });
    if (q.trim()) params.set('q', q.trim());
    if (productoId) params.set('productoId', productoId);
    if (almacenId) params.set('almacenId', almacenId);
    return this.api.get<Page<StockItem>>(`/inventario/stock?${params.toString()}`);
  }

  listMovimientos(
    productoId = '',
    almacenId = '',
    tipo = '',
    page = 0,
    size = 50,
  ): Observable<Page<Movimiento>> {
    const params = new URLSearchParams({ page: `${page}`, size: `${size}` });
    if (productoId) params.set('productoId', productoId);
    if (almacenId) params.set('almacenId', almacenId);
    if (tipo) params.set('tipo', tipo);
    return this.api.get<Page<Movimiento>>(`/inventario/movimientos?${params.toString()}`);
  }

  registrarMovimiento(input: MovimientoInput): Observable<Movimiento> {
    return this.api.post<Movimiento>('/inventario/movimientos', input);
  }

  listAlertas(pendientes = true, page = 0, size = 50): Observable<Page<Alerta>> {
    return this.api.get<Page<Alerta>>(
      `/inventario/alertas?pendientes=${pendientes}&page=${page}&size=${size}`,
    );
  }

  atenderAlerta(id: string): Observable<void> {
    return this.api.patch<void>(`/inventario/alertas/${id}/atender`);
  }

  registrarConteo(input: ConteoInput): Observable<Conteo> {
    return this.api.post<Conteo>('/inventario/conteos', input);
  }

  reporteRotacion(desde = '', hasta = '', almacenId = ''): Observable<RotacionItem[]> {
    const params = new URLSearchParams();
    if (desde) params.set('desde', desde);
    if (hasta) params.set('hasta', hasta);
    if (almacenId) params.set('almacenId', almacenId);
    const query = params.toString();
    return this.api.get<RotacionItem[]>(`/inventario/reportes/rotacion${query ? `?${query}` : ''}`);
  }
}
