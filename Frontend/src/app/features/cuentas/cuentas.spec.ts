import { Sesion } from '../../core/sesion';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Cuentas } from './cuentas';

const ANA = { id: 2, usuario: 'ana', rol: 'Recepcionista', estado: 'ACTIVO' };

describe('Cuentas', () => {
  let pagina: ComponentFixture<Cuentas>;
  let api: HttpTestingController;
  let html: HTMLElement;

  beforeEach(async () => {
    // jsdom no implementa las ventanas modales.
    HTMLDialogElement.prototype.showModal = function () {
      this.open = true;
    };
    HTMLDialogElement.prototype.close = function () {
      this.open = false;
    };
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(HttpTestingController);
    TestBed.inject(Sesion).iniciar('jefa', 'prueba').subscribe();
    api.expectOne('/api/v1/auth/login').flush({ rol: 'Administrador', token: 't' });
    pagina = TestBed.createComponent(Cuentas);
    html = pagina.nativeElement;
    api.expectOne('/api/v1/usuarios/roles').flush([
      { nombre: 'Médico', descripcion: 'Su agenda.' },
      { nombre: 'Recepcionista', descripcion: 'Citas.' },
    ]);
    api
      .expectOne('/api/v1/usuarios')
      .flush([ANA, { id: 1, usuario: 'jefa', rol: 'Administrador', estado: 'ACTIVO' }]);
    await pagina.whenStable();
  });

  afterEach(() => api.verify({ ignoreCancelled: true }));

  it('lista las cuentas y no deja editar la propia', () => {
    expect(html.querySelectorAll('li').length).toBe(2);
    expect(html.querySelectorAll('[aria-label^="Editar"]').length).toBe(1);
    expect(html.textContent).toContain('Tu cuenta');
    expect([...html.querySelectorAll('dd')].map((d) => d.textContent)).toEqual([
      '2',
      '2',
      '0',
      '0',
    ]);
  });

  it('busca por usuario y filtra por rol', async () => {
    const c = pagina.componentInstance;
    c.busqueda.set(' AN ');
    expect(c.visibles().map((x) => x.usuario)).toEqual(['ana']);
    c.filtroRol.set('Médico');
    await pagina.whenStable();
    expect(html.textContent).toContain('No hay cuentas para mostrar.');
  });

  it('crea una cuenta y muestra el error si el usuario ya existe', async () => {
    const c = pagina.componentInstance;
    c.abrir(null);
    c.guardar();
    await pagina.whenStable();
    expect(html.querySelector('#error-usuario')!.textContent).toContain('Usa de 3 a 50');
    expect(html.querySelector('#error-clave')!.textContent).toContain('Usa entre 8');
    api.expectNone({ method: 'POST', url: '/api/v1/usuarios' });
    c.formulario.patchValue({ usuario: 'ana', clave: '12345678', rol: 'Médico' });
    c.guardar();
    const p = api.expectOne({ method: 'POST', url: '/api/v1/usuarios' });
    expect(p.request.body).toEqual({
      usuario: 'ana',
      clave: '12345678',
      rol: 'Médico',
      estado: 'ACTIVO',
    });
    p.flush({ detail: 'El nombre de usuario ya existe.' }, { status: 409, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('dialog [role=alert]')!.textContent!.trim()).toBe(
      'El nombre de usuario ya existe.',
    );
    expect(html.querySelector('dialog')!.open).toBe(true);
    expect(html.querySelector('dialog label:has(:checked)')!.textContent).toContain('Su agenda.');
  });

  it('al editar manda solo rol y estado, y vuelve a cargar', async () => {
    const c = pagina.componentInstance;
    html.querySelector<HTMLButtonElement>('[aria-label="Editar ana"]')!.click();
    c.formulario.patchValue({ activa: false });
    c.guardar();
    const p = api.expectOne({ method: 'PATCH', url: '/api/v1/usuarios/2' });
    expect(p.request.body).toEqual({ rol: 'Recepcionista', estado: 'INACTIVO' });
    p.flush({ ...ANA, estado: 'INACTIVO' });
    api.expectOne('/api/v1/usuarios').flush([{ ...ANA, estado: 'INACTIVO' }]);
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.open).toBe(false);
    expect(html.textContent).toContain('Inactiva');
  });
});
