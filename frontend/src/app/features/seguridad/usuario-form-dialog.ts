import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { CrearUsuarioInput, Rol } from './seguridad.model';

@Component({
  selector: 'app-usuario-form-dialog',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  template: `
    <h2 mat-dialog-title>Nuevo usuario</h2>
    <form [formGroup]="form" (ngSubmit)="guardar()">
      <mat-dialog-content class="form">
        <mat-form-field appearance="outline">
          <mat-label>Email</mat-label>
          <input matInput type="email" formControlName="email" />
          @if (form.controls.email.invalid) {
            <mat-error>Correo inválido</mat-error>
          }
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Contraseña</mat-label>
          <input matInput type="password" formControlName="password" />
          @if (form.controls.password.invalid) {
            <mat-error>Mínimo 6 caracteres</mat-error>
          }
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Nombre</mat-label>
          <input matInput formControlName="nombre" />
        </mat-form-field>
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
        <button mat-flat-button color="primary" type="submit">Crear usuario</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: [
    `
      .form {
        display: grid;
        gap: 8px;
        padding-top: 8px;
        min-width: 400px;
      }
    `,
  ],
})
export class UsuarioFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<UsuarioFormDialog>);
  protected readonly data = inject<{ roles: Rol[] }>(MAT_DIALOG_DATA);

  protected readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
    nombre: [''],
    role: [this.data.roles[0]?.nombre ?? 'VENDEDOR', [Validators.required]],
  });

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const input: CrearUsuarioInput = {
      email: v.email,
      password: v.password,
      nombre: v.nombre || null,
      role: v.role,
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
