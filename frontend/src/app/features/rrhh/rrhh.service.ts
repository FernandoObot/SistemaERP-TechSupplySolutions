import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Page } from '../../core/models/page.model';
import { CostoDepartamento, Empleado, EmpleadoInput, Nomina } from './rrhh.model';

@Injectable({ providedIn: 'root' })
export class RrhhService {
  private readonly api = inject(ApiService);

  listEmpleados(page = 0, size = 200): Observable<Page<Empleado>> {
    return this.api.get<Page<Empleado>>(`/empleados?page=${page}&size=${size}`);
  }

  createEmpleado(input: EmpleadoInput): Observable<Empleado> {
    return this.api.post<Empleado>('/empleados', input);
  }

  updateEmpleado(id: string, input: EmpleadoInput): Observable<Empleado> {
    return this.api.put<Empleado>(`/empleados/${id}`, input);
  }

  removeEmpleado(id: string): Observable<void> {
    return this.api.delete<void>(`/empleados/${id}`);
  }

  listNominas(page = 0, size = 50): Observable<Page<Nomina>> {
    return this.api.get<Page<Nomina>>(`/nominas?page=${page}&size=${size}`);
  }

  generarNomina(periodo: string): Observable<Nomina> {
    return this.api.post<Nomina>('/nominas', { periodo });
  }

  getNomina(id: string): Observable<Nomina> {
    return this.api.get<Nomina>(`/nominas/${id}`);
  }

  costoPorDepartamento(): Observable<CostoDepartamento[]> {
    return this.api.get<CostoDepartamento[]>('/rrhh/costo-por-departamento');
  }
}
