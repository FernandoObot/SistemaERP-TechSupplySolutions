import { Component, inject } from '@angular/core';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Almacen } from '../almacenes/almacen.model';
import { Producto } from '../productos/producto.model';
import { ConteoInput } from './inventario.model';

export interface ConteoDialogData {
  productos: Producto[];
  almacenes: Almacen[];
}

@Component({
  selector: 'app-conteo-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './conteo-dialog.html',
  styleUrl: './conteo-dialog.scss',
})
export class ConteoDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<ConteoDialog>);
  protected readonly data = inject<ConteoDialogData>(MAT_DIALOG_DATA);

  protected readonly form = this.fb.nonNullable.group({
    almacenId: ['', [Validators.required]],
    observaciones: [''],
    items: this.fb.array([this.nuevoItem()]),
  });

  protected get items(): FormArray {
    return this.form.controls.items;
  }

  protected agregar(): void {
    this.items.push(this.nuevoItem());
  }

  protected quitar(index: number): void {
    if (this.items.length > 1) {
      this.items.removeAt(index);
    }
  }

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const input: ConteoInput = {
      almacenId: value.almacenId,
      observaciones: value.observaciones || null,
      items: this.items.controls.map((control) => {
        const item = control.getRawValue();
        return {
          productoId: item.productoId,
          cantidadFisica: Number(item.cantidadFisica),
        };
      }),
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }

  private nuevoItem() {
    return this.fb.nonNullable.group({
      productoId: ['', [Validators.required]],
      cantidadFisica: [0, [Validators.required, Validators.min(0)]],
    });
  }
}
