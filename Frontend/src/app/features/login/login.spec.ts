import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Login } from './login';

describe('Login', () => {
  let pagina: ComponentFixture<Login>;
  let api: HttpTestingController;
  let html: HTMLElement;

  beforeEach(async () => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(HttpTestingController);
    pagina = TestBed.createComponent(Login);
    html = pagina.nativeElement;
    await pagina.whenStable();
  });

  async function enviar(usuario: string, clave: string) {
    pagina.componentInstance.formulario.setValue({ usuario, clave });
    html.querySelector('form')!.dispatchEvent(new Event('submit'));
    await pagina.whenStable();
  }

  it('pide los datos que faltan sin llamar a la API', async () => {
    await enviar('', '');
    expect(html.querySelector('#error-usuario')!.textContent).toBe('Escribe tu usuario.');
    expect(html.querySelector('#error-clave')!.textContent).toBe('Escribe tu contraseña.');
    api.expectNone('/api/v1/auth/login');
  });

  it.each([
    [401, 'Usuario o contraseña incorrectos.'],
    [500, 'No se pudo conectar con el servidor. Intenta de nuevo.'],
  ])('con un error %i avisa y borra la contraseña', async (status, texto) => {
    await enviar('ana', 'mala');
    api.expectOne('/api/v1/auth/login').flush(null, { status, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('[role=alert]')!.textContent!.trim()).toBe(texto);
    expect(pagina.componentInstance.formulario.value.clave).toBe('');
  });

  it('con datos correctos va al inicio', async () => {
    const ir = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await enviar(' ana ', 'buena');
    const p = api.expectOne('/api/v1/auth/login');
    expect(p.request.body).toEqual({ usuario: 'ana', clave: 'buena' });
    p.flush({ token: 't', rol: 'Médico' });
    expect(ir).toHaveBeenCalledWith('/');
  });

  it('muestra y oculta la contraseña', async () => {
    html.querySelector<HTMLButtonElement>('button[type=button]')!.click();
    await pagina.whenStable();
    expect(html.querySelector<HTMLInputElement>('#clave')!.type).toBe('text');
  });
});
