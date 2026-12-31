import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Bloqueos } from './bloqueos';

const AUSENCIA = {
  id: 1,
  tipo: 'AUSENCIA',
  medico: { id: 7, nombre: 'Vera Demo' },
  inicio: '2030-01-07T08:00',
  fin: '2030-01-07T13:00',
  motivo: 'Permiso',
  citasAfectadas: [
    { id: 5, medico: 'Vera Demo', inicio: '2030-01-07T09:00', fin: '2030-01-07T09:30' },
  ],
};
const VIGENTES = '/api/v1/bloqueos?pasados=false';

describe('Bloqueos', () => {
  let pagina: ComponentFixture<Bloqueos>;
  let api: HttpTestingController;
  let html: HTMLElement;

  async function listar(filas: object[], url = VIGENTES) {
    api.expectOne(url).flush(filas);
    await pagina.whenStable();
  }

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
    pagina = TestBed.createComponent(Bloqueos);
    html = pagina.nativeElement;
    api.expectOne('/api/v1/medicos').flush([
      { id: 7, nombres: 'Vera', apellidos: 'Demo', estado: 'ACTIVO' },
      { id: 8, nombres: 'Otto', apellidos: 'Demo', estado: 'INACTIVO' },
    ]);
    await listar([AUSENCIA]);
  });

  afterEach(() => {
    vi.restoreAllMocks();
    api.verify({ ignoreCancelled: true });
  });

  it('muestra el periodo y las citas afectadas', () => {
    expect(html.textContent).toContain('Ausencia · Vera Demo');
    expect(html.textContent).toContain('07/01/2030 08:00 – 07/01/2030 13:00');
    expect(html.querySelector('details')!.textContent).toContain('1 cita afectada.');
    expect(html.querySelector('details li')!.textContent).toContain('07/01/2030 09:00 – 09:30');
  });

  it('exige médico, fechas en orden y motivo antes de enviar', async () => {
    const c = pagina.componentInstance;
    c.abrir();
    await pagina.whenStable();
    expect(html.querySelectorAll('#bloqueo-medico option').length).toBe(2);
    c.guardar();
    await pagina.whenStable();
    for (const id of ['medico', 'inicio', 'fin', 'motivo'])
      expect(html.querySelector('#error-' + id)!.textContent).not.toBe('');
    c.formulario.setValue({
      tipo: 'AUSENCIA',
      medico: 7,
      inicio: '2030-01-07T09:00',
      fin: '2030-01-07T09:00',
      motivo: 'x',
    });
    c.guardar();
    await pagina.whenStable();
    expect(html.querySelector('#error-fin')!.textContent).toContain('posterior');
  });

  it('registra un feriado sin médico y muestra el rechazo de la API', async () => {
    const c = pagina.componentInstance;
    c.abrir();
    c.formulario.setValue({
      tipo: 'FERIADO',
      medico: 7,
      inicio: '2030-01-07T00:00',
      fin: '2030-01-08T00:00',
      motivo: 'Feriado',
    });
    c.guardar();
    const ruta = { method: 'POST', url: '/api/v1/bloqueos' };
    api
      .expectOne(ruta)
      .flush({ detail: 'El periodo ya terminó.' }, { status: 400, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('dialog [role=alert]')!.textContent).toContain('ya terminó');
    c.guardar();
    const p = api.expectOne(ruta);
    expect(p.request.body.idMedico).toBeNull();
    p.flush({ ...AUSENCIA, id: 2, tipo: 'FERIADO', medico: null, citasAfectadas: [] });
    await listar([AUSENCIA]);
    expect(html.querySelector('dialog')!.open).toBe(false);
    expect(html.textContent).toContain('Se guardó el bloqueo. Sin citas afectadas.');
  });

  it('corrige solo las fechas y el motivo', async () => {
    const c = pagina.componentInstance;
    html.querySelector<HTMLButtonElement>('[aria-label^="Corregir Ausencia"]')!.click();
    await pagina.whenStable();
    expect(html.querySelector('#bloqueo-tipo')).toBeNull();
    c.formulario.patchValue({ fin: '2030-01-07T10:00' });
    c.guardar();
    const p = api.expectOne({ method: 'PATCH', url: '/api/v1/bloqueos/1' });
    expect(p.request.body).toEqual({
      inicio: '2030-01-07T08:00',
      fin: '2030-01-07T10:00',
      motivo: 'Permiso',
    });
    p.flush({ ...AUSENCIA, fin: '2030-01-07T10:00' });
    await listar([]);
    expect(html.textContent).toContain('No hay bloqueos vigentes ni futuros.');
  });

  it('consulta los pasados y pregunta antes de descartar', async () => {
    const c = pagina.componentInstance;
    c.alternar();
    await listar([], '/api/v1/bloqueos?pasados=true');
    expect(html.textContent).toContain('No hay bloqueos pasados.');
    c.abrir();
    c.formulario.markAsDirty();
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    c.descartar();
    expect(html.querySelector('dialog')!.open).toBe(true);
  });
});
