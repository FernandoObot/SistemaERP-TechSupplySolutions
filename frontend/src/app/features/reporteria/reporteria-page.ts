import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import {
  CarteraItem,
  TopProducto,
  VentasPorCliente,
  VentasPorLinea,
} from './reporteria.model';
import { ReporteriaService } from './reporteria.service';

@Component({
  selector: 'app-reporteria-page',
  imports: [
    CurrencyPipe,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatTabsModule,
    MatTableModule,
  ],
  templateUrl: './reporteria-page.html',
  styleUrl: './reporteria-page.scss',
})
export class ReporteriaPage implements OnInit {
  private readonly service = inject(ReporteriaService);

  protected readonly ventasCliente = signal<VentasPorCliente[]>([]);
  protected readonly ventasLinea = signal<VentasPorLinea[]>([]);
  protected readonly topProductos = signal<TopProducto[]>([]);
  protected readonly cartera = signal<CarteraItem[]>([]);
  protected readonly error = signal<string | null>(null);

  protected readonly desde = signal(this.primerDiaMes());
  protected readonly hasta = signal(this.hoy());

  protected readonly clienteColumns = ['cliente', 'facturas', 'total'];
  protected readonly lineaColumns = ['linea', 'cantidad', 'total'];
  protected readonly productoColumns = ['sku', 'nombre', 'cantidad', 'total'];
  protected readonly carteraColumns = [
    'factura',
    'cliente',
    'monto',
    'saldo',
    'vencimiento',
    'estado',
    'diasVencido',
  ];

  ngOnInit(): void {
    this.cargarVentas();
    this.cargarCartera();
  }

  protected cargarVentas(): void {
    this.error.set(null);
    this.service.ventasPorCliente(this.desde(), this.hasta()).subscribe({
      next: (rows) => this.ventasCliente.set(rows),
      error: () => this.error.set('No se pudo cargar ventas por cliente.'),
    });
    this.service.ventasPorLinea(this.desde(), this.hasta()).subscribe({
      next: (rows) => this.ventasLinea.set(rows),
      error: () => this.error.set('No se pudo cargar ventas por línea.'),
    });
    this.service.topProductos(this.desde(), this.hasta()).subscribe({
      next: (rows) => this.topProductos.set(rows),
      error: () => this.error.set('No se pudo cargar el top de productos.'),
    });
  }

  protected cargarCartera(): void {
    this.service.cartera().subscribe({
      next: (rows) => this.cartera.set(rows),
      error: () => this.error.set('No se pudo cargar la cartera.'),
    });
  }

  protected exportarClientes(): void {
    this.exportar(
      'ventas-por-cliente',
      ['Cliente', 'Facturas', 'Total'],
      this.ventasCliente().map((v) => [v.cliente, v.facturas, v.total]),
    );
  }

  protected exportarLineas(): void {
    this.exportar(
      'ventas-por-linea',
      ['Línea', 'Cantidad', 'Total'],
      this.ventasLinea().map((v) => [v.linea, v.cantidad, v.total]),
    );
  }

  protected exportarProductos(): void {
    this.exportar(
      'top-productos',
      ['SKU', 'Producto', 'Cantidad', 'Total'],
      this.topProductos().map((v) => [v.sku, v.nombre, v.cantidad, v.total]),
    );
  }

  protected exportarCartera(): void {
    this.exportar(
      'cartera',
      ['Factura', 'Cliente', 'Monto', 'Saldo', 'Vencimiento', 'Estado', 'Días vencido'],
      this.cartera().map((v) => [
        v.factura,
        v.cliente,
        v.monto,
        v.saldo,
        v.vencimiento ?? '',
        v.estado,
        v.diasVencido,
      ]),
    );
  }

  private exportar(nombre: string, headers: string[], filas: (string | number)[][]): void {
    const esc = (v: string | number) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const csv = [headers, ...filas].map((fila) => fila.map(esc).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${nombre}.csv`;
    link.click();
    URL.revokeObjectURL(url);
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
