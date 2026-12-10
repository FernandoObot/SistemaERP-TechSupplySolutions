import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Empleado, EmpleadoInput } from './rrhh.model';

@Component({
  selector: 'app-empleado-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatAutocompleteModule,
    MatButtonModule,
    MatCheckboxModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './empleado-form-dialog.html',
  styleUrl: './empleado-form-dialog.scss',
})
export class EmpleadoFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<EmpleadoFormDialog>);
  protected readonly data = inject<Empleado | null>(MAT_DIALOG_DATA);

  protected readonly puestos = [
    'Director General',
    'Gerente de Compras',
    'Jefe de Almacén',
    'Gerente Comercial',
    'Contador General',
    'Jefe de RRHH',
    'Encargado de TI',
    'Comprador',
    'Almacenista',
    'Vendedor',
    'Analista Contable',
    'Analista de RRHH',
    'Auxiliar Administrativo',
  ];

  protected readonly departamentos = [
    'Dirección General',
    'Compras',
    'Almacén y Logística',
    'Ventas y Comercial',
    'Contabilidad y Finanzas',
    'Recursos Humanos',
    'TI',
  ];

  protected readonly form = this.fb.nonNullable.group({
    nombre: [this.data?.nombre ?? '', [Validators.required]],
    email: [this.data?.email ?? ''],
    puesto: [this.data?.puesto ?? '', [Validators.required]],
    departamento: [this.data?.departamento ?? '', [Validators.required]],
    salario: [this.data?.salario ?? 0, [Validators.required, Validators.min(0.01)]],
    activo: [this.data?.activo ?? true],
  });

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const input: EmpleadoInput = {
      nombre: v.nombre,
      email: v.email || null,
      puesto: v.puesto,
      departamento: v.departamento,
      salario: Number(v.salario),
      activo: v.activo,
    };
    this.dialogRef.close(input);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
