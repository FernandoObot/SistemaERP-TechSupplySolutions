import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { CuentaPorCobrar, PagoInput } from './venta.model';

@Component({
  selector: 'app-pago-dialog',
  imports: [
    CurrencyPipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './pago-dialog.html',
  styleUrl: './pago-dialog.scss',
})
export class PagoDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<PagoDialog>);
  protected readonly cuenta = inject<CuentaPorCobrar>(MAT_DIALOG_DATA);

  protected readonly medios = ['EFECTIVO', 'TRANSFERENCIA', 'TARJETA', 'CHEQUE'];

  protected readonly form = this.fb.nonNullable.group({
    monto: [this.cuenta.saldo, [Validators.required, Validators.min(0.01)]],
    medio: ['TRANSFERENCIA', [Validators.required]],
    referencia: [''],
  });

  protected guardar(): void {
    const monto = Number(this.form.controls.monto.value);
    if (monto > this.cuenta.saldo) {
      this.form.controls.monto.setErrors({ excede: true });
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const input: PagoInput = {
      monto,
      medio: v.medio,
      referencia: v.referencia || null,
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
