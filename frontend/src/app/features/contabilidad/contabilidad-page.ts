import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import {
  Asiento,
  BalanceGeneral,
  BalanceRow,
  EstadoResultados,
  PlanCuenta,
} from './contabilidad.model';
import { ContabilidadService } from './contabilidad.service';
import { PlanCuentaFormDialog } from './plan-cuenta-form-dialog';

@Component({
  selector: 'app-contabilidad-page',
  imports: [
    CurrencyPipe,
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatTabsModule,
    MatTableModule,
  ],
  templateUrl: './contabilidad-page.html',
  styleUrl: './contabilidad-page.scss',
})
export class ContabilidadPage implements OnInit {
  private readonly service = inject(ContabilidadService);
  private readonly dialog = inject(MatDialog);

  protected readonly planCuentas = signal<PlanCuenta[]>([]);
  protected readonly asientos = signal<Asiento[]>([]);
  protected readonly balance = signal<BalanceRow[]>([]);
  protected readonly estado = signal<EstadoResultados | null>(null);
  protected readonly balanceGeneral = signal<BalanceGeneral | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly desde = signal(this.primerDiaMes());
  protected readonly hasta = signal(this.hoy());

  protected readonly cuentaColumns = [
    'codigo',
    'nombre',
    'tipo',
    'naturaleza',
    'nivel',
    'activa',
    'acciones',
  ];
  protected readonly asientoColumns = [
    'numero',
    'fecha',
    'descripcion',
    'referencia',
    'origen',
    'estado',
    'totalDebe',
    'totalHaber',
  ];
  protected readonly balanceColumns = ['codigo', 'nombre', 'tipo', 'debe', 'haber', 'saldo'];

  ngOnInit(): void {
    this.cargarPlanCuentas();
    this.cargarAsientos();
    this.generarReportes();
  }

  protected cargarPlanCuentas(): void {
    this.service.listPlanCuentas().subscribe({
      next: (page) => this.planCuentas.set(page.items),
      error: () => this.error.set('No se pudo cargar el plan de cuentas. ¿Aplicaste la migración de contabilidad?'),
    });
  }

  protected cargarAsientos(): void {
    this.service.listAsientos().subscribe({
      next: (page) => this.asientos.set(page.items),
      error: () => this.error.set('No se pudieron cargar los asientos.'),
    });
  }

  protected generarReportes(): void {
    this.error.set(null);
    this.service.balancePrueba(this.desde(), this.hasta()).subscribe({
      next: (rows) => this.balance.set(rows),
      error: () => this.error.set('No se pudo generar el balance de prueba.'),
    });
    this.service.estadoResultados(this.desde(), this.hasta()).subscribe({
      next: (e) => this.estado.set(e),
      error: () => this.error.set('No se pudo generar el estado de resultados.'),
    });
    this.service.balanceGeneral(this.desde(), this.hasta()).subscribe({
      next: (b) => this.balanceGeneral.set(b),
      error: () => this.error.set('No se pudo generar el balance general.'),
    });
  }

  protected nuevaCuenta(): void {
    this.dialog
      .open(PlanCuentaFormDialog, {
        data: { cuenta: null, cuentas: this.planCuentas() },
        width: '560px',
        maxWidth: '95vw',
      })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.service.createPlanCuenta(input).subscribe({
          next: () => {
            this.cargarPlanCuentas();
            this.generarReportes();
          },
          error: (err) => this.error.set(err?.error?.message ?? 'No se pudo crear la cuenta.'),
        });
      });
  }

  protected editarCuenta(cuenta: PlanCuenta): void {
    this.dialog
      .open(PlanCuentaFormDialog, {
        data: { cuenta, cuentas: this.planCuentas() },
        width: '560px',
        maxWidth: '95vw',
      })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.service.updatePlanCuenta(cuenta.id, input).subscribe({
          next: () => {
            this.cargarPlanCuentas();
            this.generarReportes();
          },
          error: (err) => this.error.set(err?.error?.message ?? 'No se pudo actualizar la cuenta.'),
        });
      });
  }

  protected desactivarCuenta(cuenta: PlanCuenta): void {
    if (!window.confirm(`¿Desactivar la cuenta ${cuenta.codigo} — ${cuenta.nombre}?`)) return;
    this.service.removePlanCuenta(cuenta.id).subscribe({
      next: () => this.cargarPlanCuentas(),
      error: () => this.error.set('No se pudo desactivar la cuenta.'),
    });
  }

  private hoy(): string {
    return new Date().toISOString().slice(0, 10);
  }

  private primerDiaMes(): string {
    const now = new Date();
    const mes = `${now.getMonth() + 1}`.padStart(2, '0');
    return `${now.getFullYear()}-${mes}-01`;
  }
}
