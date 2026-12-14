import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { Almacen } from '../almacenes/almacen.model';

@Component({
  selector: 'app-convertir-dialog',
  imports: [ReactiveFormsModule, MatButtonModule, MatDialogModule, MatFormFieldModule, MatSelectModule],
  templateUrl: './convertir-dialog.html',
  styleUrl: './convertir-dialog.scss',
})
export class ConvertirDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<ConvertirDialog>);
  protected readonly almacenes = inject<Almacen[]>(MAT_DIALOG_DATA);

  protected readonly form = this.fb.nonNullable.group({
    almacenId: ['', [Validators.required]],
  });

  protected convertir(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.dialogRef.close(this.form.getRawValue().almacenId);
  }

  protected cancelar(): void {
    this.dialogRef.close();
  }
}
