import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import { Almacen } from '../almacenes/almacen.model';
import { AlmacenService } from '../almacenes/almacen.service';
import { Producto } from '../productos/producto.model';
import { ProductoService } from '../productos/producto.service';
import { ConteoDialog } from './conteo-dialog';
import { Alerta, Conteo, RotacionItem, StockItem, Movimiento } from './inventario.model';
import { InventarioService } from './inventario.service';
import { MovimientoFormDialog } from './movimiento-form-dialog';

@Component({
  selector: 'app-inventario-page',
  imports: [
    CurrencyPipe,
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    MatTabsModule,
    MatTableModule,
  ],
  templateUrl: './inventario-page.html',
  styleUrl: './inventario-page.scss',
})
export class InventarioPage implements OnInit {
  private readonly service = inject(InventarioService);
  private readonly productoService = inject(ProductoService);
  private readonly almacenService = inject(AlmacenService);
  private readonly dialog = inject(MatDialog);

  protected readonly tab = signal(0);
  protected readonly stock = signal<StockItem[]>([]);
  protected readonly movimientos = signal<Movimiento[]>([]);
  protected readonly alertas = signal<Alerta[]>([]);
  protected readonly rotacion = signal<RotacionItem[]>([]);
  protected readonly productos = signal<Producto[]>([]);
  protected readonly almacenes = signal<Almacen[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly mensaje = signal<string | null>(null);

  protected readonly stockQ = signal('');
  protected readonly stockAlmacen = signal('');
  protected readonly movProducto = signal('');
  protected readonly movAlmacen = signal('');
  protected readonly movTipo = signal('');
  protected readonly rotDesde = signal(this.primerDiaMes());
  protected readonly rotHasta = signal(this.hoy());

  protected readonly stockColumns = [
    'sku',
    'producto',
    'almacen',
    'cantidad',
    'disponible',
    'puntoReorden',
    'estado',
    'actualizado',
  ];
  protected readonly movColumns = [
    'fecha',
    'tipo',
    'producto',
    'almacen',
    'cantidad',
    'referencia',
    'motivo',
  ];
  protected readonly rotColumns = [
    'sku',
    'producto',
    'entradas',
    'salidas',
    'stockActual',
    'consumoValor',
    'clase',
  ];

  ngOnInit(): void {
    this.cargarCatalogos();
    this.cargarTodo();
  }

  protected cargarTodo(): void {
    this.cargarStock();
    this.cargarMovimientos();
    this.cargarAlertas();
    this.cargarRotacion();
  }

  protected cargarStock(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.listStock(this.stockQ(), '', this.stockAlmacen(), 0, 100).subscribe({
      next: (page) => {
        this.stock.set(page.items);
        this.loading.set(false);
      },
      error: () => {
        this.error.set(
          'No se pudo cargar el stock. Verifica que la API esté corriendo y la migración de inventario aplicada.',
        );
        this.loading.set(false);
      },
    });
  }

  protected cargarMovimientos(): void {
    this.service
      .listMovimientos(this.movProducto(), this.movAlmacen(), this.movTipo(), 0, 50)
      .subscribe({
        next: (page) => this.movimientos.set(page.items),
        error: () => this.error.set('No se pudieron cargar los movimientos.'),
      });
  }

  protected cargarAlertas(): void {
    this.service.listAlertas(true, 0, 50).subscribe({
      next: (page) => this.alertas.set(page.items),
      error: () => undefined,
    });
  }

  protected cargarRotacion(): void {
    this.service.reporteRotacion(this.rotDesde(), this.rotHasta(), this.stockAlmacen()).subscribe({
      next: (items) => this.rotacion.set(items),
      error: () => this.error.set('No se pudo generar el reporte de rotación.'),
    });
  }

  protected buscarStock(): void {
    this.cargarStock();
  }

  protected filtrarMovimientos(): void {
    this.cargarMovimientos();
  }

  protected abrirMovimiento(): void {
    this.dialog
      .open(MovimientoFormDialog, {
        data: { productos: this.productos(), almacenes: this.almacenes() },
        width: '520px',
      })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.service.registrarMovimiento(input).subscribe({
          next: (mov) => {
            this.mensaje.set(
              `Movimiento ${mov.tipo} registrado: ${mov.cantidad} unidades.`,
            );
            this.cargarTodo();
          },
          error: (err) =>
            this.error.set(err?.error?.message ?? 'No se pudo registrar el movimiento.'),
        });
      });
  }

  protected abrirConteo(): void {
    this.dialog
      .open(ConteoDialog, {
        data: { productos: this.productos(), almacenes: this.almacenes() },
        width: '600px',
      })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.service.registrarConteo(input).subscribe({
          next: (conteo: Conteo) => {
            const ajustes = conteo.ajustes.filter((a) => a.ajustado).length;
            this.mensaje.set(
              `Conteo registrado: ${conteo.ajustes.length} productos revisados, ${ajustes} ajustes aplicados.`,
            );
            this.cargarTodo();
          },
          error: (err) =>
            this.error.set(err?.error?.message ?? 'No se pudo registrar el conteo.'),
        });
      });
  }

  protected atender(alerta: Alerta): void {
    this.service.atenderAlerta(alerta.id).subscribe({
      next: () => this.cargarAlertas(),
      error: () => this.error.set('No se pudo marcar la alerta como atendida.'),
    });
  }

  protected productoLabel(id: string): string {
    const producto = this.productos().find((p) => p.id === id);
    return producto ? `${producto.sku} — ${producto.nombre}` : id;
  }

  protected almacenLabel(id: string): string {
    const almacen = this.almacenes().find((a) => a.id === id);
    return almacen ? `${almacen.codigo} — ${almacen.nombre}` : id;
  }

  private cargarCatalogos(): void {
    this.productoService.list(0, 200).subscribe({
      next: (page) => this.productos.set(page.items),
      error: () => undefined,
    });
    this.almacenService.list().subscribe({
      next: (page) => this.almacenes.set(page.items),
      error: () => undefined,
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
