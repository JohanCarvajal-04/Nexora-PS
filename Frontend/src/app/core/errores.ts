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
/** Textos propios de Spring, en inglés. */
const DE_SPRING = /^(Invalid request|Failed to|No static resource)/;

/** Muestra el motivo que envía la API, si está escrito para el usuario. */
export function mensaje(e: HttpErrorResponse): string {
  if (e.status === 0 || e.status >= 500)
    return 'No se pudo conectar con el servidor. Intenta de nuevo.';
  const detalle: string | undefined = e.error?.detail;
  if (detalle && !DE_SPRING.test(detalle)) return detalle;
  switch (e.status) {
    case 400:
      return 'Revisa los valores y formatos indicados.';
    case 403:
      return 'Tu cuenta no tiene permiso para esta acción.';
    case 404:
      return 'Este recurso no está disponible.';
    default:
      return 'No se pudo completar la acción.';
  }
}
