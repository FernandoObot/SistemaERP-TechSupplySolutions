import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Page } from '../../core/models/page.model';
import {
  Asiento,
  BalanceGeneral,
  BalanceRow,
  EstadoResultados,
  PlanCuenta,
  PlanCuentaInput,
} from './contabilidad.model';

@Injectable({ providedIn: 'root' })
export class ContabilidadService {
  private readonly api = inject(ApiService);

  listPlanCuentas(page = 0, size = 200): Observable<Page<PlanCuenta>> {
    return this.api.get<Page<PlanCuenta>>(`/plan-cuentas?page=${page}&size=${size}`);
  }

  createPlanCuenta(input: PlanCuentaInput): Observable<PlanCuenta> {
    return this.api.post<PlanCuenta>('/plan-cuentas', input);
  }

  updatePlanCuenta(id: string, input: PlanCuentaInput): Observable<PlanCuenta> {
    return this.api.put<PlanCuenta>(`/plan-cuentas/${id}`, input);
  }

  removePlanCuenta(id: string): Observable<void> {
    return this.api.delete<void>(`/plan-cuentas/${id}`);
  }

  listAsientos(page = 0, size = 50): Observable<Page<Asiento>> {
    return this.api.get<Page<Asiento>>(`/asientos?page=${page}&size=${size}`);
  }

  balancePrueba(desde = '', hasta = ''): Observable<BalanceRow[]> {
    return this.api.get<BalanceRow[]>(`/contabilidad/balance-prueba?${this.rango(desde, hasta)}`);
  }

  estadoResultados(desde = '', hasta = ''): Observable<EstadoResultados> {
    return this.api.get<EstadoResultados>(
      `/contabilidad/estado-resultados?${this.rango(desde, hasta)}`,
    );
  }

  balanceGeneral(desde = '', hasta = ''): Observable<BalanceGeneral> {
    return this.api.get<BalanceGeneral>(
      `/contabilidad/balance-general?${this.rango(desde, hasta)}`,
    );
  }

  private rango(desde: string, hasta: string): string {
    const params = new URLSearchParams();
    if (desde) params.set('desde', desde);
    if (hasta) params.set('hasta', hasta);
    return params.toString();
  }
}
