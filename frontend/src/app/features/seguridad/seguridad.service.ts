import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { CrearUsuarioInput, Rol, RolInput, UsuarioCuenta } from './seguridad.model';

@Injectable({ providedIn: 'root' })
export class SeguridadService {
  private readonly api = inject(ApiService);

  listarUsuarios(): Observable<UsuarioCuenta[]> {
    return this.api.get<UsuarioCuenta[]>('/usuarios');
  }

  crearUsuario(input: CrearUsuarioInput): Observable<UsuarioCuenta> {
    return this.api.post<UsuarioCuenta>('/usuarios', input);
  }

  actualizarRol(id: string, role: string): Observable<UsuarioCuenta> {
    return this.api.put<UsuarioCuenta>(`/usuarios/${id}/rol`, { role });
  }

  eliminarUsuario(id: string): Observable<void> {
    return this.api.delete<void>(`/usuarios/${id}`);
  }

  listarRoles(): Observable<Rol[]> {
    return this.api.get<Rol[]>('/roles');
  }

  crearRol(input: RolInput): Observable<Rol> {
    return this.api.post<Rol>('/roles', input);
  }
}
