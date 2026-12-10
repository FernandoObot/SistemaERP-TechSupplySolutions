import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { Observable, finalize } from 'rxjs';
import { Cliente } from './cliente.model';
import { ClienteService } from './cliente.service';
import { ClienteFormDialog } from './cliente-form-dialog';

@Component({
  selector: 'app-clientes-list',
  imports: [
    CurrencyPipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MatTableModule,
  ],
  templateUrl: './clientes-list.html',
  styleUrl: './clientes-list.scss',
})
export class ClientesList implements OnInit {
  private readonly service = inject(ClienteService);
  private readonly dialog = inject(MatDialog);

  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly loading = signal(true);
  protected readonly peticiones = signal(0);
  protected readonly cargando = computed(() => this.peticiones() > 0);
  protected readonly error = signal<string | null>(null);
  protected readonly columns = [
    'nombre',
    'contacto',
    'email',
    'telefono',
    'limiteCredito',
    'saldo',
    'activo',
    'acciones',
  ];

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.track(this.service.list()).subscribe({
      next: (page) => {
        this.clientes.set(page.items);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar los clientes. ¿Está corriendo el backend y aplicada la migración?');
        this.loading.set(false);
      },
    });
  }

  protected openDialog(cliente: Cliente | null): void {
    this.dialog
      .open(ClienteFormDialog, { data: cliente, width: '560px' })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return;
        const request = cliente
          ? this.service.update(cliente.id, result)
          : this.service.create(result);
        this.track(request).subscribe({
          next: () => this.load(),
          error: (err) => this.error.set(err?.error?.message ?? 'No se pudo guardar el cliente.'),
        });
      });
  }

  private track<T>(obs: Observable<T>): Observable<T> {
    this.peticiones.update((n) => n + 1);
    return obs.pipe(finalize(() => this.peticiones.update((n) => Math.max(0, n - 1))));
  }

  protected remove(cliente: Cliente): void {
    if (!window.confirm(`¿Desactivar el cliente "${cliente.nombre}"?`)) return;
    this.track(this.service.remove(cliente.id)).subscribe({
      next: () => this.load(),
      error: () => this.error.set('No se pudo desactivar el cliente.'),
    });
  }
}
