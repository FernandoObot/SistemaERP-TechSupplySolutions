import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Almacen } from '../almacenes/almacen.model';
import { Producto } from '../productos/producto.model';
import { MovimientoInput, TipoMovimiento } from './inventario.model';

export interface MovimientoDialogData {
  productos: Producto[];
  almacenes: Almacen[];
}

@Component({
  selector: 'app-movimiento-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './movimiento-form-dialog.html',
  styleUrl: './movimiento-form-dialog.scss',
})
export class MovimientoFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<MovimientoFormDialog>);
  protected readonly data = inject<MovimientoDialogData>(MAT_DIALOG_DATA);

  protected readonly tipos: TipoMovimiento[] = ['ENTRADA', 'SALIDA', 'AJUSTE'];

  protected readonly form = this.fb.nonNullable.group({
    tipo: ['ENTRADA' as TipoMovimiento, [Validators.required]],
    productoId: ['', [Validators.required]],
    almacenId: ['', [Validators.required]],
    cantidad: [1, [Validators.required]],
    referencia: [''],
    motivo: [''],
  });

  protected get esAjuste(): boolean {
    return this.form.controls.tipo.value === 'AJUSTE';
  }

  protected guardar(): void {
    const value = this.form.getRawValue();
    const cantidad = Number(value.cantidad);
    if (value.tipo === 'AJUSTE') {
      if (cantidad === 0) {
        this.form.controls.cantidad.setErrors({ cero: true });
        return;
      }
      if (!value.motivo.trim()) {
        this.form.controls.motivo.setErrors({ required: true });
        return;
      }
    } else if (cantidad <= 0) {
      this.form.controls.cantidad.setErrors({ min: true });
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const input: MovimientoInput = {
      tipo: value.tipo,
      productoId: value.productoId,
      almacenId: value.almacenId,
      cantidad,
      referencia: value.referencia || null,
      motivo: value.motivo || null,
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
