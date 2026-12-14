import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Cliente, ClienteInput } from './cliente.model';

@Component({
  selector: 'app-cliente-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatAutocompleteModule,
    MatButtonModule,
    MatCheckboxModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './cliente-form-dialog.html',
  styleUrl: './cliente-form-dialog.scss',
})
export class ClienteFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<ClienteFormDialog>);
  protected readonly data = inject<Cliente | null>(MAT_DIALOG_DATA);

  protected readonly zonas = [
    'Norte',
    'Sur',
    'Centro',
    'Oriente',
    'Occidente',
    'Metropolitana',
  ];

  protected readonly form = this.fb.nonNullable.group({
    nombre: [this.data?.nombre ?? '', [Validators.required]],
    contacto: [this.data?.contacto ?? ''],
    email: [this.data?.email ?? ''],
    telefono: [this.data?.telefono ?? ''],
    direccion: [this.data?.direccion ?? ''],
    limiteCredito: [this.data?.limiteCredito ?? 0, [Validators.required, Validators.min(0)]],
    zonaEntrega: [this.data?.zonaEntrega ?? ''],
    activo: [this.data?.activo ?? true],
  });

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const input: ClienteInput = {
      nombre: v.nombre,
      contacto: v.contacto || null,
      email: v.email || null,
      telefono: v.telefono || null,
      direccion: v.direccion || null,
      limiteCredito: Number(v.limiteCredito),
      zonaEntrega: v.zonaEntrega || null,
      activo: v.activo,
    };
    this.dialogRef.close(input);
  }

  protected cancel(): void {
    this.dialogRef.close();
  }
}
