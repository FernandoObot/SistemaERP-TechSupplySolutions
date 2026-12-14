import { Injectable, computed, signal } from '@angular/core';
import { environment } from '../../../environments/environment';

export interface SessionUser {
  id: string;
  email: string;
  name: string;
  roles: string[];
}

const USER_KEY = 'erp_session_user';
const TOKEN_KEY = 'erp_access_token';

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly user = signal<SessionUser | null>(this.cargarUsuario());
  readonly autenticado = computed(() => this.user() !== null);
  private readonly accessToken = signal<string | null>(localStorage.getItem(TOKEN_KEY));

  esConfigurado(): boolean {
    return !!environment.supabaseUrl && !!environment.supabaseAnonKey;
  }

  token(): string | null {
    return this.accessToken();
  }

  async login(email: string, password: string): Promise<void> {
    if (!this.esConfigurado()) {
      this.guardar(
        { id: 'demo', email, name: 'Usuario Demo', roles: ['ADMIN'] },
        null,
      );
      return;
    }

    const response = await fetch(
      `${environment.supabaseUrl.replace(/\/$/, '')}/auth/v1/token?grant_type=password`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          apikey: environment.supabaseAnonKey,
        },
        body: JSON.stringify({ email, password }),
      },
    );

    if (!response.ok) {
      const body = await response.json().catch(() => null);
      const mensaje =
        body?.error_description ?? body?.msg ?? body?.error ?? 'Credenciales inválidas';
      throw new Error(mensaje);
    }

    const data = await response.json();
    const appMetadata = data.user?.app_metadata ?? {};
    const userMetadata = data.user?.user_metadata ?? {};
    const rol = appMetadata.role ?? userMetadata.role ?? 'CLIENTE';
    const roles = Array.isArray(rol) ? rol.map(String) : [String(rol)];

    this.guardar(
      {
        id: data.user?.id ?? '',
        email: data.user?.email ?? email,
        name: userMetadata.nombre ?? userMetadata.name ?? data.user?.email ?? email,
        roles,
      },
      data.access_token ?? null,
    );
  }

  logout(): void {
    this.user.set(null);
    this.accessToken.set(null);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(TOKEN_KEY);
  }

  hasRole(role: string): boolean {
    return this.user()?.roles.includes(role) ?? false;
  }

  hasAnyRole(roles: string[]): boolean {
    if (roles.length === 0) return true;
    const usuario = this.user();
    if (!usuario) return !this.esConfigurado();
    if (usuario.roles.includes('ADMIN')) return true;
    return roles.some((rol) => usuario.roles.includes(rol));
  }

  hasPermission(resource: string, action: string): boolean {
    return this.hasRole('ADMIN') || `${resource}:${action}`.length > 0;
  }

  private guardar(usuario: SessionUser, token: string | null): void {
    this.user.set(usuario);
    this.accessToken.set(token);
    localStorage.setItem(USER_KEY, JSON.stringify(usuario));
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  }

  private cargarUsuario(): SessionUser | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as SessionUser;
    } catch {
      return null;
    }
  }
}
