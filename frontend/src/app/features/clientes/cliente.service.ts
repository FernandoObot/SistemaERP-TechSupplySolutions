import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Page } from '../../core/models/page.model';
import { Cliente, ClienteInput } from './cliente.model';

@Injectable({ providedIn: 'root' })
export class ClienteService {
  private readonly api = inject(ApiService);

  list(page = 0, size = 100): Observable<Page<Cliente>> {
    return this.api.get<Page<Cliente>>(`/clientes?page=${page}&size=${size}`);
  }

  create(input: ClienteInput): Observable<Cliente> {
    return this.api.post<Cliente>('/clientes', input);
  }

  update(id: string, input: ClienteInput): Observable<Cliente> {
    return this.api.put<Cliente>(`/clientes/${id}`, input);
  }

  remove(id: string): Observable<void> {
    return this.api.delete<void>(`/clientes/${id}`);
  }
}
