import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, finalize, map, of, tap, throwError } from 'rxjs';

export type Rol = 'Administrador' | 'Recepcionista' | 'Médico';

interface DatosSesion {
  usuario: string;
  rol: Rol;
  token: string;
}

const CLAVE = 'nexora.sesion';
const LOGIN = '/api/v1/auth/login';

@Injectable({ providedIn: 'root' })
export class Sesion {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  // sessionStorage: sobrevive a recargar la página y se borra al cerrar la pestaña.
  private readonly datos = signal<DatosSesion | null>(
    JSON.parse(sessionStorage.getItem(CLAVE) ?? 'null'),
  );

  readonly usuario = computed(() => this.datos()?.usuario);
  readonly rol = computed(() => this.datos()?.rol);
  readonly token = computed(() => this.datos()?.token);

  iniciar(usuario: string, clave: string) {
    return this.http
      .post<{ token: string; rol: Rol }>(LOGIN, { usuario, clave })
      .pipe(tap(({ token, rol }) => this.guardar({ usuario, token, rol })));
  }

  /** Pregunta a la API si la sesión sigue vigente y actualiza el rol. */
  comprobar() {
    return this.http.get<{ usuario: string; rol: Rol }>('/api/v1/auth/sesion').pipe(
      tap(({ usuario, rol }) => this.guardar({ usuario, rol, token: this.token()! })),
      map(() => true),
    );
  }

  cerrar() {
    return this.http.post<void>('/api/v1/auth/logout', null).pipe(finalize(() => this.olvidar()));
  }

  olvidar() {
    sessionStorage.removeItem(CLAVE);
    this.datos.set(null);
    this.router.navigateByUrl('/login');
  }

  private guardar(datos: DatosSesion) {
    sessionStorage.setItem(CLAVE, JSON.stringify(datos));
    this.datos.set(datos);
  }
}

/** Agrega el token a cada petición. Si la API responde 401, la sesión ya no sirve. */
export const interceptorSesion: HttpInterceptorFn = (peticion, siguiente) => {
  const sesion = inject(Sesion);
  const token = sesion.token();
  if (!token || !peticion.url.startsWith('/api/') || peticion.url === LOGIN) {
    return siguiente(peticion);
  }
  return siguiente(peticion.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((e: HttpErrorResponse) => {
      if (e.status === 401) {
        sesion.olvidar();
      }
      return throwError(() => e);
    }),
  );
};

export const conSesion: CanActivateFn = () => {
  const sesion = inject(Sesion);
  const aLogin = inject(Router).parseUrl('/login');
  return sesion.token() ? sesion.comprobar().pipe(catchError(() => of(aLogin))) : aLogin;
};

export const sinSesion: CanActivateFn = () =>
  !inject(Sesion).token() || inject(Router).parseUrl('/');

/** Solo decide qué se muestra; el permiso real lo comprueba la API. */
export const conRol: CanActivateFn = (ruta) =>
  (ruta.data['roles'] as Rol[]).includes(inject(Sesion).rol()!) || inject(Router).parseUrl('/');
