import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { DashboardResumen } from '../reporteria/reporteria.model';
import { ReporteriaService } from '../reporteria/reporteria.service';

interface Metric {
  label: string;
  value: string;
  icon: string;
  hint: string;
}

@Component({
  selector: 'app-dashboard',
  imports: [MatButtonModule, MatCardModule, MatIconModule, RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  private readonly service = inject(ReporteriaService);

  protected readonly resumen = signal<DashboardResumen | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly metrics = computed<Metric[]>(() => {
    const r = this.resumen();
    const dinero = (v: number | undefined) => (v === undefined ? '—' : `$${v.toFixed(2)}`);
    const numero = (v: number | undefined) => (v === undefined ? '—' : `${v}`);
    return [
      {
        label: 'Ventas de hoy',
        value: dinero(r?.ventasHoy),
        icon: 'payments',
        hint: 'Facturas emitidas hoy',
      },
      {
        label: 'Ventas del mes',
        value: dinero(r?.ventasMes),
        icon: 'trending_up',
        hint: 'Acumulado del mes',
      },
      {
        label: 'Facturas del mes',
        value: numero(r?.facturasMes),
        icon: 'receipt_long',
        hint: 'Documentos emitidos',
      },
      {
        label: 'Productos con stock bajo',
        value: numero(r?.productosStockBajo),
        icon: 'warning',
        hint: 'En o bajo el punto de reorden',
      },
      {
        label: 'Órdenes de compra pendientes',
        value: numero(r?.ordenesCompraPendientes),
        icon: 'shopping_cart',
        hint: 'Borrador, enviadas o parciales',
      },
      {
        label: 'Cuentas por cobrar',
        value: dinero(r?.cuentasPorCobrar),
        icon: 'account_balance_wallet',
        hint: 'Saldo pendiente de clientes',
      },
    ];
  });

  ngOnInit(): void {
    this.service.dashboard().subscribe({
      next: (r) => this.resumen.set(r),
      error: () => this.error.set('No se pudo cargar el dashboard. ¿Está corriendo el backend?'),
    });
  }
}
