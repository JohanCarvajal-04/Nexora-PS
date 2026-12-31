import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Medicos } from './medicos';

const PEDIATRIA = { id: 1, nombre: 'Pediatría' };
const VERA = {
  id: 7,
  nombres: 'Vera',
  apellidos: 'Demo',
  especialidad: PEDIATRIA,
  estado: 'ACTIVO',
  cuenta: null,
};
const OTTO = {
  id: 8,
  nombres: 'Otto',
  apellidos: 'Demo',
  especialidad: { id: 2, nombre: 'Cardiología' },
  estado: 'INACTIVO',
  cuenta: { id: 30, usuario: 'otto' },
};

describe('Medicos', () => {
  let pagina: ComponentFixture<Medicos>;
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
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(HttpTestingController);
    pagina = TestBed.createComponent(Medicos);
    html = pagina.nativeElement;
    api.expectOne('/api/v1/especialidades').flush([OTTO.especialidad, PEDIATRIA]);
    api.expectOne('/api/v1/medicos').flush([OTTO, VERA]);
    await pagina.whenStable();
  });

  afterEach(() => api.verify());

  it('muestra especialidad, estado y cuenta, y solo ofrece vincular a quien no tiene', () => {
    expect(html.querySelectorAll('li').length).toBe(2);
    expect(html.textContent).toContain('Cuenta otto');
    expect(html.querySelectorAll('[aria-label^="Vincular"]').length).toBe(1);
    expect([...html.querySelectorAll('dd')].map((d) => d.textContent)).toEqual([
      '2',
      '1',
      '1',
      '1',
    ]);
  });

  it('busca por nombre y filtra por especialidad', async () => {
    const c = pagina.componentInstance;
    c.busqueda.set(' VERA d');
    expect(c.visibles().map((m) => m.id)).toEqual([7]);
    c.filtroEspecialidad.set('2');
    await pagina.whenStable();
    expect(html.textContent).toContain('No hay médicos para mostrar.');
  });

  it('exige los datos y registra un médico', async () => {
    const c = pagina.componentInstance;
    c.abrir(null);
    c.formulario.patchValue({ nombres: '  ' });
    c.guardar();
    await pagina.whenStable();
    expect(html.querySelector('#error-nombres')!.textContent).toContain('Escribe');
    expect(html.querySelector('#error-apellidos')!.textContent).toContain('Escribe');
    expect(html.querySelector('#error-especialidad')!.textContent).toContain('Elige');
    c.formulario.patchValue({ nombres: ' Lía ', apellidos: 'Demo', idEspecialidad: 1 });
    c.guardar();
    const p = api.expectOne({ method: 'POST', url: '/api/v1/medicos' });
    expect(p.request.body).toEqual({
      nombres: 'Lía',
      apellidos: 'Demo',
      idEspecialidad: 1,
      estado: 'ACTIVO',
    });
    p.flush({ ...VERA, id: 9, nombres: 'Lía' });
    api.expectOne({ method: 'GET', url: '/api/v1/medicos' }).flush([]);
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.open).toBe(false);
    expect(html.textContent).toContain('Se guardó el médico Lía Demo.');
  });

  it('agrega una especialidad y la deja elegida; si existe, muestra el error', async () => {
    const c = pagina.componentInstance;
    c.abrir(null);
    c.agregando.set(true);
    c.nuevaEspecialidad.setValue('Pediatría');
    c.agregarEspecialidad();
    api
      .expectOne({ method: 'POST', url: '/api/v1/especialidades' })
      .flush({ detail: 'La especialidad ya existe.' }, { status: 409, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('#error-nueva')!.textContent).toBe('La especialidad ya existe.');
    c.nuevaEspecialidad.setValue(' Alergología ');
    c.agregarEspecialidad();
    const p = api.expectOne({ method: 'POST', url: '/api/v1/especialidades' });
    expect(p.request.body).toEqual({ nombre: 'Alergología' });
    p.flush({ id: 3, nombre: 'Alergología' });
    expect(c.formulario.controls.idEspecialidad.value).toBe(3);
    expect(c.especialidades()[0].nombre).toBe('Alergología');
  });

  it('al desactivar avisa y envía el estado', async () => {
    const c = pagina.componentInstance;
    html.querySelector<HTMLButtonElement>('[aria-label="Editar Vera Demo"]')!.click();
    c.formulario.patchValue({ activo: false });
    pagina.changeDetectorRef.markForCheck();
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.textContent).toContain('Recepción no verá');
    c.guardar();
    const p = api.expectOne({ method: 'PATCH', url: '/api/v1/medicos/7' });
    expect(p.request.body.estado).toBe('INACTIVO');
    p.flush({ ...VERA, estado: 'INACTIVO' });
    api.expectOne({ method: 'GET', url: '/api/v1/medicos' }).flush([]);
  });

  it('ofrece solo cuentas libres, activas y con rol Médico, y la vincula', async () => {
    const c = pagina.componentInstance;
    html.querySelector<HTMLButtonElement>('[aria-label^="Vincular"]')!.click();
    api.expectOne('/api/v1/usuarios').flush([
      { id: 30, usuario: 'otto', rol: 'Médico', estado: 'ACTIVO' },
      { id: 31, usuario: 'vera', rol: 'Médico', estado: 'ACTIVO' },
      { id: 32, usuario: 'baja', rol: 'Médico', estado: 'INACTIVO' },
      { id: 33, usuario: 'ana', rol: 'Recepcionista', estado: 'ACTIVO' },
    ]);
    await pagina.whenStable();
    expect(c.libres().map((x) => x.usuario)).toEqual(['vera']);
    c.vincular();
    await pagina.whenStable();
    expect(html.querySelector('#error-cuenta')!.textContent).toBe('Elige una cuenta.');
    c.cuenta.setValue(31);
    c.vincular();
    const p = api.expectOne({ method: 'PUT', url: '/api/v1/medicos/7/cuenta' });
    expect(p.request.body).toEqual({ idUsuario: 31 });
    p.flush({ detail: 'El médico ya tiene una cuenta.' }, { status: 409, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelectorAll('dialog')[1].textContent).toContain('ya tiene una cuenta');
    expect(html.querySelectorAll('dialog')[1].open).toBe(true);
  });
});
