import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import { Observable, finalize } from 'rxjs';
import { Almacen } from '../almacenes/almacen.model';
import { AlmacenService } from '../almacenes/almacen.service';
import { Cliente } from '../clientes/cliente.model';
import { ClienteService } from '../clientes/cliente.service';
import { Producto } from '../productos/producto.model';
import { ProductoService } from '../productos/producto.service';
import { ConvertirDialog } from './convertir-dialog';
import { CotizacionFormDialog } from './cotizacion-form-dialog';
import { PagoDialog } from './pago-dialog';
import { Cotizacion, CuentaPorCobrar, Factura, OrdenVenta } from './venta.model';
import { VentaService } from './venta.service';

@Component({
  selector: 'app-ventas-page',
  imports: [
    CurrencyPipe,
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MatTabsModule,
    MatTableModule,
  ],
  templateUrl: './ventas-page.html',
  styleUrl: './ventas-page.scss',
})
export class VentasPage implements OnInit {
  private readonly service = inject(VentaService);
  private readonly clienteService = inject(ClienteService);
  private readonly productoService = inject(ProductoService);
  private readonly almacenService = inject(AlmacenService);
  private readonly dialog = inject(MatDialog);

  protected readonly cotizaciones = signal<Cotizacion[]>([]);
  protected readonly ordenes = signal<OrdenVenta[]>([]);
  protected readonly facturas = signal<Factura[]>([]);
  protected readonly cuentas = signal<CuentaPorCobrar[]>([]);
  protected readonly clientes = signal<Cliente[]>([]);
  protected readonly productos = signal<Producto[]>([]);
  protected readonly almacenes = signal<Almacen[]>([]);
  protected readonly loading = signal(false);
  protected readonly peticiones = signal(0);
  protected readonly cargando = computed(() => this.peticiones() > 0);
  protected readonly error = signal<string | null>(null);
  protected readonly mensaje = signal<string | null>(null);

  protected readonly cotColumns = ['folio', 'cliente', 'vigencia', 'estado', 'total', 'acciones'];
  protected readonly ovColumns = ['folio', 'cliente', 'almacen', 'estado', 'total', 'acciones'];
  protected readonly facColumns = ['folio', 'cliente', 'fecha', 'total', 'estado'];
  protected readonly cxcColumns = ['factura', 'cliente', 'monto', 'saldo', 'vencimiento', 'estado', 'acciones'];

  ngOnInit(): void {
    this.cargarCatalogos();
    this.cargarTodo();
  }

  protected cargarTodo(): void {
    this.cargarCotizaciones();
    this.cargarOrdenes();
    this.cargarFacturas();
    this.cargarCuentas();
  }

  protected cargarCotizaciones(): void {
    this.track(this.service.listCotizaciones()).subscribe({
      next: (page) => this.cotizaciones.set(page.items),
      error: () => this.fallo('No se pudieron cargar las cotizaciones.'),
    });
  }

  protected cargarOrdenes(): void {
    this.track(this.service.listOrdenes()).subscribe({
      next: (page) => this.ordenes.set(page.items),
      error: () => this.fallo('No se pudieron cargar las órdenes de venta.'),
    });
  }

  protected cargarFacturas(): void {
    this.track(this.service.listFacturas()).subscribe({
      next: (page) => this.facturas.set(page.items),
      error: () => this.fallo('No se pudieron cargar las facturas.'),
    });
  }

  protected cargarCuentas(): void {
    this.track(this.service.listCuentas()).subscribe({
      next: (page) => this.cuentas.set(page.items),
      error: () => this.fallo('No se pudieron cargar las cuentas por cobrar.'),
    });
  }

  protected nuevaCotizacion(): void {
    this.dialog
      .open(CotizacionFormDialog, {
        data: { clientes: this.clientes(), productos: this.productos() },
        width: '900px',
        maxWidth: '95vw',
        maxHeight: '90vh',
      })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.track(this.service.createCotizacion(input)).subscribe({
          next: (cot) => {
            this.mensaje.set(`Cotización ${cot.folio} creada.`);
            this.cargarCotizaciones();
          },
          error: (err) => this.fallo(err?.error?.message ?? 'No se pudo crear la cotización.'),
        });
      });
  }

  protected convertir(cotizacion: Cotizacion): void {
    this.dialog
      .open(ConvertirDialog, { data: this.almacenes(), width: '400px' })
      .afterClosed()
      .subscribe((almacenId) => {
        if (!almacenId) return;
        this.track(this.service.convertirCotizacion(cotizacion.id, almacenId)).subscribe({
          next: (ov) => {
            this.mensaje.set(`Cotización ${cotizacion.folio} convertida en ${ov.folio}.`);
            this.cargarCotizaciones();
            this.cargarOrdenes();
          },
          error: (err) => this.fallo(err?.error?.message ?? 'No se pudo convertir la cotización.'),
        });
      });
  }

  protected confirmar(ov: OrdenVenta): void {
    if (!window.confirm(`¿Confirmar ${ov.folio}? Se validará el crédito y se reservará stock.`)) return;
    this.track(this.service.confirmarOrden(ov.id)).subscribe({
      next: (confirmada) => {
        this.mensaje.set(`${confirmada.folio} confirmada; stock reservado.`);
        this.cargarOrdenes();
      },
      error: (err) => this.fallo(err?.error?.message ?? 'No se pudo confirmar la orden.'),
    });
  }

  protected facturar(ov: OrdenVenta): void {
    if (!window.confirm(`¿Facturar ${ov.folio}? Se descontará el stock y se generará la cuenta por cobrar.`)) return;
    this.track(this.service.facturarOrden(ov.id)).subscribe({
      next: (factura) => {
        this.mensaje.set(`Factura ${factura.folio} emitida por ${factura.total}.`);
        this.cargarOrdenes();
        this.cargarFacturas();
        this.cargarCuentas();
      },
      error: (err) => this.fallo(err?.error?.message ?? 'No se pudo facturar la orden.'),
    });
  }

  protected pagar(cuenta: CuentaPorCobrar): void {
    this.dialog
      .open(PagoDialog, { data: cuenta, width: '420px' })
      .afterClosed()
      .subscribe((input) => {
        if (!input) return;
        this.track(this.service.registrarPago(cuenta.id, input)).subscribe({
          next: () => {
            this.mensaje.set('Pago registrado.');
            this.cargarCuentas();
          },
          error: (err) => this.fallo(err?.error?.message ?? 'No se pudo registrar el pago.'),
        });
      });
  }

  protected clienteNombre(id: string): string {
    return this.clientes().find((c) => c.id === id)?.nombre ?? id;
  }

  protected almacenNombre(id: string): string {
    const a = this.almacenes().find((x) => x.id === id);
    return a ? `${a.codigo} — ${a.nombre}` : id;
  }

  protected facturaFolio(id: string): string {
    return this.facturas().find((f) => f.id === id)?.folio ?? id;
  }

  private cargarCatalogos(): void {
    this.loading.set(true);
    this.track(this.clienteService.list(0, 200)).subscribe({
      next: (page) => this.clientes.set(page.items),
      error: () => undefined,
    });
    this.track(this.productoService.list(0, 200)).subscribe({
      next: (page) => this.productos.set(page.items),
      error: () => undefined,
    });
    this.track(this.almacenService.list()).subscribe({
      next: (page) => {
        this.almacenes.set(page.items);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  private track<T>(obs: Observable<T>): Observable<T> {
    this.peticiones.update((n) => n + 1);
    return obs.pipe(finalize(() => this.peticiones.update((n) => Math.max(0, n - 1))));
  }

  private fallo(message: string): void {
    this.error.set(message);
  }
}
