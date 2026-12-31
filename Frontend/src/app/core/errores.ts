import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { catchError, throwError, tap } from 'rxjs';
export const errores: HttpInterceptorFn = (peticion, siguiente) =>
  siguiente(peticion).pipe(
    tap({ complete: () => console.info('INFO', peticion.method) }),
    catchError((error: HttpErrorResponse) => {
      const nivel = error.status >= 500 || !error.status ? 'ERROR' : 'WARN';
      console.warn(nivel, peticion.method, error.status);
      return throwError(() => error);
    }),
  );
export function explicar(error: HttpErrorResponse) {
  switch (error.status) {
    case 403:
      return 'Tu cuenta no tiene permiso para esta acción.';
    case 409:
      return 'Ya existe un registro o cambió su versión. Revisa la identificación y actualiza los datos.';
    case 400:
      return 'Revisa los valores y formatos indicados.';
    case 404:
      return 'Recurso no disponible. Consulta con administración.';
    default:
      return 'No se pudo completar la operación. Inténtalo nuevamente.';
  }
}
/** Muestra el motivo que envía la API. */
export function mensaje(e: HttpErrorResponse): string {
  return e.status === 0 || e.status >= 500
    ? 'No se pudo conectar con el servidor. Intenta de nuevo.'
    : (e.error?.detail ?? 'No se pudo completar la acción.');
}
