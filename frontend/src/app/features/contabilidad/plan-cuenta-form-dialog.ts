import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import {
  Naturaleza,
  PlanCuenta,
  PlanCuentaInput,
  TipoCuenta,
} from './contabilidad.model';

export interface PlanCuentaDialogData {
  cuenta: PlanCuenta | null;
  cuentas: PlanCuenta[];
}

@Component({
  selector: 'app-plan-cuenta-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCheckboxModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './plan-cuenta-form-dialog.html',
  styleUrl: './plan-cuenta-form-dialog.scss',
})
export class PlanCuentaFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<PlanCuentaFormDialog>);
  protected readonly data = inject<PlanCuentaDialogData>(MAT_DIALOG_DATA);
  protected readonly cuenta = this.data.cuenta;

  protected readonly tipos: TipoCuenta[] = ['ACTIVO', 'PASIVO', 'CAPITAL', 'INGRESO', 'GASTO'];
  protected readonly naturalezas: Naturaleza[] = ['DEUDORA', 'ACREEDORA'];

  protected readonly form = this.fb.nonNullable.group({
    codigo: [this.cuenta?.codigo ?? '', [Validators.required]],
    nombre: [this.cuenta?.nombre ?? '', [Validators.required]],
    tipo: [(this.cuenta?.tipo ?? 'ACTIVO') as TipoCuenta, [Validators.required]],
    naturaleza: [(this.cuenta?.naturaleza ?? 'DEUDORA') as Naturaleza, [Validators.required]],
    nivel: [this.cuenta?.nivel ?? 1, [Validators.required, Validators.min(1)]],
    padreId: [this.cuenta?.padreId ?? ''],
    activa: [this.cuenta?.activa ?? true],
  });

  constructor() {
    this.form.controls.tipo.valueChanges.subscribe((tipo) => {
      this.form.controls.naturaleza.setValue(
        tipo === 'ACTIVO' || tipo === 'GASTO' ? 'DEUDORA' : 'ACREEDORA',
      );
    });
  }

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const input: PlanCuentaInput = {
      codigo: v.codigo,
      nombre: v.nombre,
      tipo: v.tipo,
      naturaleza: v.naturaleza,
      nivel: Number(v.nivel),
      padreId: v.padreId || null,
      activa: v.activa,
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
