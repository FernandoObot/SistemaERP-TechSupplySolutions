import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { NotificacionService } from './notificacion.service';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notificacion = inject(NotificacionService);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) {
        const body = error.error as { message?: string; details?: unknown } | null;
        const base =
          body && typeof body === 'object' && typeof body.message === 'string'
            ? body.message
            : `No se pudo completar la operación (HTTP ${error.status}).`;
        const detalles =
          body && Array.isArray(body.details) && body.details.length > 0
            ? ` (${body.details.join('; ')})`
            : '';
        notificacion.error(`${base}${detalles}`);
      } else {
        notificacion.error('Ocurrió un error inesperado.');
      }
      return throwError(() => error);
    }),
  );
};
