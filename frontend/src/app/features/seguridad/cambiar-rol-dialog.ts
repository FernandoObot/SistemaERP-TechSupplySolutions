import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { Rol, UsuarioCuenta } from './seguridad.model';

@Component({
  selector: 'app-cambiar-rol-dialog',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatSelectModule],
  template: `
    <h2 mat-dialog-title>Cambiar rol</h2>
    <form [formGroup]="form" (ngSubmit)="guardar()">
      <mat-dialog-content class="form">
        <p class="hint">{{ data.usuario.email }}</p>
        <mat-form-field appearance="outline">
          <mat-label>Rol</mat-label>
          <mat-select formControlName="role">
            @for (r of data.roles; track r.id) {
              <mat-option [value]="r.nombre">{{ r.nombre }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-stroked-button type="button" (click)="cancelar()">Cancelar</button>
        <button mat-flat-button color="primary" type="submit">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: [
    `
      .form { display: grid; gap: 8px; padding-top: 8px; min-width: 320px; }
      .hint { color: #5f6368; font-size: 13px; margin: 0; }
    `,
  ],
})
export class CambiarRolDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<CambiarRolDialog>);
  protected readonly data = inject<{ usuario: UsuarioCuenta; roles: Rol[] }>(MAT_DIALOG_DATA);

  protected readonly form = this.fb.nonNullable.group({
    role: [this.data.usuario.role, [Validators.required]],
  });

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.dialogRef.close(this.form.getRawValue().role);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
