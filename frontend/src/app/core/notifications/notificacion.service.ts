import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

@Injectable({ providedIn: 'root' })
export class NotificacionService {
  private readonly snack = inject(MatSnackBar);

  error(mensaje: string): void {
    this.mostrar(mensaje, 'snack-error');
  }

  exito(mensaje: string): void {
    this.mostrar(mensaje, 'snack-exito');
  }

  info(mensaje: string): void {
    this.mostrar(mensaje, 'snack-info');
  }

  private mostrar(mensaje: string, panelClass: string): void {
    this.snack.open(mensaje, 'Cerrar', {
      duration: 5000,
      panelClass: [panelClass],
      horizontalPosition: 'right',
      verticalPosition: 'top',
    });
  }
}
