import { Injectable, computed, signal } from '@angular/core';

const MINIMO_VISIBLE_MS = 300;

@Injectable({ providedIn: 'root' })
export class LoadingService {
  private readonly pendientes = signal(0);
  readonly activo = computed(() => this.pendientes() > 0);

  iniciar(): void {
    this.pendientes.update((n) => n + 1);
  }

  terminar(): void {
    // Mantiene la barra visible un mínimo para que no parpadee en peticiones rápidas.
    setTimeout(() => this.pendientes.update((n) => Math.max(0, n - 1)), MINIMO_VISIBLE_MS);
  }
}
