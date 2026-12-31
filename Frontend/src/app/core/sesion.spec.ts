import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../app.routes';
import { Rol, Sesion, interceptorSesion } from './sesion';

describe('Sesion', () => {
  let api: HttpTestingController;
  let sesion: Sesion;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        provideHttpClient(withInterceptors([interceptorSesion])),
        provideHttpClientTesting(),
      ],
    });
    api = TestBed.inject(HttpTestingController);
    sesion = TestBed.inject(Sesion);
  });

  function entrar(rol: Rol) {
    sesion.iniciar('ana', 'x').subscribe();
    api.expectOne('/api/v1/auth/login').flush({ token: 't', rol });
  }

  async function abrir(url: string, rol: Rol) {
    const pagina = await RouterTestingHarness.create();
    const ida = pagina.navigateByUrl(url);
    // Si la guarda redirige, la sesión se comprueba otra vez.
    const respuestas = setInterval(() =>
      api.match('/api/v1/auth/sesion').forEach((p) => p.flush({ usuario: 'ana', rol })),
    );
    await ida.finally(() => clearInterval(respuestas));
    return pagina.fixture.nativeElement as HTMLElement;
  }

  it('manda el token después de entrar y no en el login', () => {
    entrar('Médico');
    TestBed.inject(HttpClient).get('/api/v1/x').subscribe();
    expect(api.expectOne('/api/v1/x').request.headers.get('Authorization')).toBe('Bearer t');
    sesion.iniciar('ana', 'x').subscribe();
    expect(api.expectOne('/api/v1/auth/login').request.headers.has('Authorization')).toBe(false);
  });

  it('un 401 borra la sesión', () => {
    entrar('Médico');
    TestBed.inject(HttpClient)
      .get('/api/v1/x')
      .subscribe({ error: () => undefined });
    api.expectOne('/api/v1/x').flush(null, { status: 401, statusText: 'No' });
    expect(sesion.token()).toBeUndefined();
    expect(sessionStorage.length).toBe(0);
  });

  it('sin sesión lleva al login', async () => {
    await RouterTestingHarness.create('/pacientes');
    expect(TestBed.inject(Router).url).toBe('/login');
  });

  it('muestra solo el menú del rol', async () => {
    entrar('Recepcionista');
    const menu = (await abrir('/', 'Recepcionista')).querySelector('nav')!;
    expect([...menu.querySelectorAll('a')].map((a) => a.textContent!.trim())).toEqual([
      'Inicio',
      'Agenda',
      'Pacientes',
      'Alertas',
      'Excepciones',
    ]);
  });

  it('no deja abrir por dirección un módulo de otro rol', async () => {
    entrar('Recepcionista');
    await abrir('/reportes', 'Recepcionista');
    expect(TestBed.inject(Router).url).toBe('/');
  });
});
