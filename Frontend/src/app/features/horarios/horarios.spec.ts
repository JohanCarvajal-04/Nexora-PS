import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Horarios } from './horarios';

const LUNES = { id: 1, dia: 1, inicio: '08:00', fin: '12:00', estado: 'ACTIVO' };
const VIEJA = { id: 2, dia: 2, inicio: '09:00', fin: '10:00', estado: 'INACTIVO' };

describe('Horarios', () => {
  let pagina: ComponentFixture<Horarios>;
  let api: HttpTestingController;
  let html: HTMLElement;

  function elegir(id: string) {
    const lista = html.querySelector<HTMLSelectElement>('#horario-medico')!;
    lista.value = id;
    lista.dispatchEvent(new Event('change'));
    return lista;
  }

  async function responder(id: number, franjas: object[]) {
    api.expectOne(`/api/v1/medicos/${id}/horarios`).flush(franjas);
    api.expectOne(`/api/v1/medicos/${id}/duraciones`).flush([
      { idTipo: 1, tipo: 'Primera consulta', minutos: 45 },
      { idTipo: 2, tipo: 'Seguimiento', minutos: null },
    ]);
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
    pagina = TestBed.createComponent(Horarios);
    html = pagina.nativeElement;
    api.expectOne('/api/v1/medicos').flush([
      { id: 7, nombres: 'Vera', apellidos: 'Demo', estado: 'ACTIVO' },
      { id: 8, nombres: 'Otto', apellidos: 'Demo', estado: 'INACTIVO' },
    ]);
    await pagina.whenStable();
    elegir('7');
    await responder(7, [LUNES, VIEJA]);
  });

  afterEach(() => {
    vi.restoreAllMocks();
    api.verify({ ignoreCancelled: true });
  });

  it('muestra la semana, oculta las inactivas y dice qué falta', async () => {
    expect(html.querySelectorAll('li').length).toBe(7);
    expect(html.textContent).toContain('08:00 – 12:00');
    expect(html.textContent).not.toContain('09:00 – 10:00');
    expect(html.textContent).toContain('falta: la duración de Seguimiento.');
    pagina.componentInstance.verInactivas.set(true);
    await pagina.whenStable();
    expect(html.textContent).toContain('09:00 – 10:00');
  });

  it('exige horas en orden, agrega la franja y muestra el cruce', async () => {
    const c = pagina.componentInstance;
    html.querySelector<HTMLButtonElement>('[aria-label="Agregar franja el Martes"]')!.click();
    c.guardar();
    await pagina.whenStable();
    expect(html.querySelector('#error-inicio')!.textContent).toBe('Indica la hora inicial.');
    c.formulario.patchValue({ inicio: '12:00', fin: '08:00' });
    c.guardar();
    await pagina.whenStable();
    expect(html.querySelector('#error-fin')!.textContent).toContain('posterior');
    c.formulario.patchValue({ inicio: '08:00', fin: '12:00' });
    c.guardar();
    const ruta = { method: 'POST', url: '/api/v1/medicos/7/horarios' };
    api.expectOne(ruta).flush({ detail: 'La franja se cruza.' }, { status: 409, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('dialog [role=alert]')!.textContent).toContain('se cruza');
    c.guardar();
    const p = api.expectOne(ruta);
    expect(p.request.body).toEqual({ dia: 2, inicio: '08:00', fin: '12:00' });
    p.flush({ ...LUNES, id: 3, dia: 2 });
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.open).toBe(false);
    expect(html.textContent).toContain('Se guardó la franja del martes.');
    expect(c.semana()[1].franjas.map((f) => f.id)).toEqual([3]);
  });

  it('desactiva una franja', async () => {
    const c = pagina.componentInstance;
    html.querySelector<HTMLButtonElement>('[aria-label^="Editar Lunes"]')!.click();
    c.formulario.patchValue({ activa: false });
    c.guardar();
    const p = api.expectOne({ method: 'PATCH', url: '/api/v1/medicos/7/horarios/1' });
    expect(p.request.body.estado).toBe('INACTIVO');
    p.flush({ ...LUNES, estado: 'INACTIVO' });
    await pagina.whenStable();
    expect(html.textContent).toContain('falta: una franja activa');
  });

  it('valida y guarda la duración', async () => {
    const c = pagina.componentInstance;
    const fila = c.duraciones()[1];
    for (const malo of [null, 0, 2.5, 1441]) {
      fila.control.setValue(malo);
      c.guardarDuracion(fila);
    }
    fila.control.setValue(30);
    c.guardarDuracion(fila);
    const p = api.expectOne({ method: 'PUT', url: '/api/v1/medicos/7/duraciones/2' });
    expect(p.request.body).toEqual({ minutos: 30 });
    p.flush({ idTipo: 2, tipo: 'Seguimiento', minutos: 30 });
    await pagina.whenStable();
    expect(c.falta()).toBe('');
    expect(html.textContent).toContain('Seguimiento: 30 minutos.');
  });

  it('no cambia de médico si se decide conservar lo escrito', async () => {
    const confirmar = vi.spyOn(window, 'confirm').mockReturnValue(false);
    pagina.componentInstance.duraciones()[0].control.markAsDirty();
    expect(elegir('8').value).toBe('7');
    confirmar.mockReturnValue(true);
    elegir('8');
    await responder(8, []);
    expect(pagina.componentInstance.elegido()).toBe(8);
    expect(html.textContent).toContain('No atiende');
  });
});
