import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

@Component({
  selector: 'app-nomina-dialog',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>Generar nómina</h2>
    <form [formGroup]="form" (ngSubmit)="generar()">
      <mat-dialog-content class="form">
        <p class="hint">Se generará la nómina de todos los empleados activos y su asiento contable.</p>
        <mat-form-field appearance="outline">
          <mat-label>Periodo</mat-label>
          <input matInput formControlName="periodo" placeholder="YYYY-MM" />
          @if (form.controls.periodo.invalid) {
            <mat-error>Usa el formato YYYY-MM</mat-error>
          }
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-stroked-button type="button" (click)="cancelar()">Cancelar</button>
        <button mat-flat-button color="primary" type="submit">Generar</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: [
    `
      .form {
        display: grid;
        gap: 8px;
        padding-top: 8px;
        min-width: 340px;
      }
      .hint {
        color: #5f6368;
        font-size: 13px;
      }
    `,
  ],
})
export class NominaDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<NominaDialog>);

  protected readonly form = this.fb.nonNullable.group({
    periodo: [this.periodoActual(), [Validators.pattern(/^\d{4}-(0[1-9]|1[0-2])$/)]],
  });

  protected generar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.dialogRef.close(this.form.getRawValue().periodo);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }

  private periodoActual(): string {
    const now = new Date();
    return `${now.getFullYear()}-${`${now.getMonth() + 1}`.padStart(2, '0')}`;
  }
}
