import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Cliente } from '../clientes/cliente.model';
import { Producto } from '../productos/producto.model';
import { CotizacionInput } from './venta.model';

export interface CotizacionDialogData {
  clientes: Cliente[];
  productos: Producto[];
}

@Component({
  selector: 'app-cotizacion-form-dialog',
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './cotizacion-form-dialog.html',
  styleUrl: './cotizacion-form-dialog.scss',
})
export class CotizacionFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<CotizacionFormDialog>);
  protected readonly data = inject<CotizacionDialogData>(MAT_DIALOG_DATA);

  protected readonly form = this.fb.nonNullable.group({
    clienteId: ['', [Validators.required]],
    vigencia: [this.fechaPorDefecto(), [Validators.required]],
    observaciones: [''],
    detalles: this.fb.array([this.nuevaLinea()]),
  });

  protected get detalles(): FormArray {
    return this.form.controls.detalles;
  }

  protected agregarLinea(): void {
    this.detalles.push(this.nuevaLinea());
  }

  protected quitarLinea(index: number): void {
    if (this.detalles.length > 1) {
      this.detalles.removeAt(index);
    }
  }

  protected onProducto(index: number, productoId: string): void {
    const producto = this.data.productos.find((p) => p.id === productoId);
    if (producto) {
      this.detalles.at(index).get('precioUnitario')?.setValue(producto.precio);
    }
  }

  protected subtotal(index: number): number {
    const v = this.detalles.at(index).getRawValue();
    return Math.max(0, Number(v.cantidad ?? 0) * Number(v.precioUnitario ?? 0) - Number(v.descuento ?? 0));
  }

  protected subtotalGeneral(): number {
    return this.detalles.controls.reduce((acc, _, i) => acc + this.subtotal(i), 0);
  }

  protected impuestos(): number {
    return Math.round(this.subtotalGeneral() * 0.16 * 100) / 100;
  }

  protected total(): number {
    return Math.round((this.subtotalGeneral() + this.impuestos()) * 100) / 100;
  }

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const input: CotizacionInput = {
      clienteId: v.clienteId,
      vigencia: v.vigencia,
      observaciones: v.observaciones || null,
      detalles: this.detalles.controls.map((control) => {
        const d = control.getRawValue();
        return {
          productoId: d.productoId,
          cantidad: Number(d.cantidad),
          precioUnitario: Number(d.precioUnitario),
          descuento: Number(d.descuento),
        };
      }),
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }

  private nuevaLinea() {
    return this.fb.nonNullable.group({
      productoId: ['', [Validators.required]],
      cantidad: [1, [Validators.required, Validators.min(1)]],
      precioUnitario: [0, [Validators.required, Validators.min(0)]],
      descuento: [0, [Validators.required, Validators.min(0)]],
    });
  }

  private fechaPorDefecto(): string {
    return new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString().slice(0, 10);
  }
}
