import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Rol, Sesion } from '../../core/sesion';
import { Paciente } from './api-pacientes';
import { Pacientes } from './pacientes';

const LUNA: Paciente = {
  id: 7,
  tipoIdentificacion: 'Cedula',
  numeroIdentificacion: '9900000001',
  nombres: 'Luna',
  apellidos: 'Demo',
  fechaNacimiento: '1990-05-10',
  direccion: 'Calle Demo',
  telefono: '0990000001',
  correo: null,
  contactoPendiente: true,
  contactoAlternativo: { nombre: 'Marta', telefono: '0990000103', autorizado: true },
};
const API = '/api/v1/pacientes';

describe('Pacientes', () => {
  let pagina: ComponentFixture<Pacientes>;
  let api: HttpTestingController;
  let html: HTMLElement;

  beforeEach(() => {
    // jsdom no implementa las ventanas modales.
    HTMLDialogElement.prototype.showModal = function () {
      this.open = true;
    };
    HTMLDialogElement.prototype.close = function () {
      this.open = false;
    };
  });

  afterEach(() => api.verify());

  async function entrar(rol: Rol) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Sesion, useValue: { rol: () => rol } },
      ],
    });
    api = TestBed.inject(HttpTestingController);
    pagina = TestBed.createComponent(Pacientes);
    html = pagina.nativeElement;
    await pagina.whenStable();
  }

  async function escribir(id: string, valor: string) {
    const campo = html.querySelector<HTMLInputElement>('#paciente-' + id)!;
    campo.value = valor;
    campo.dispatchEvent(new Event('input'));
    await pagina.whenStable();
  }

  async function pulsar(texto: string) {
    const botones = [...html.querySelectorAll('button')];
    botones.find((b) => b.textContent!.trim() === texto)!.click();
    await pagina.whenStable();
  }

  async function buscar(texto: string) {
    await escribir('criterio', texto);
    await pulsar('Buscar');
    return api.expectOne((p) => p.url === API && p.params.get('q') === texto.trim());
  }

  async function mostrar(...lista: Paciente[]) {
    (await buscar('demo')).flush(lista);
    await pagina.whenStable();
  }

  const error = (campo: string) => html.querySelector('#error-' + campo)!.textContent;

  it('no consulta sin criterio y distingue carga, resultados y vacío', async () => {
    await entrar('Recepcionista');
    await pulsar('Buscar');
    expect(error('criterio')).toContain('Escribe');
    const peticion = await buscar(' demo ');
    expect(html.textContent).toContain('Buscando');
    peticion.flush([LUNA]);
    await pagina.whenStable();
    expect(html.textContent).toContain('Luna Demo');
    expect(html.textContent).toContain('Contacto pendiente');
    expect(html.textContent).toContain('Marta');
    await mostrar();
    expect(html.textContent).toContain('No hay pacientes');
    expect(html.textContent).toContain('Registrar paciente');
  });

  it('si la búsqueda falla no muestra detalles ni ofrece registrar', async () => {
    await entrar('Recepcionista');
    (await buscar('demo')).flush('traza privada', { status: 500, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('[role=alert]')!.textContent).toContain('No se pudo');
    expect(html.textContent).not.toContain('traza privada');
    expect(html.textContent).not.toContain('Registrar paciente');
  });

  it('el médico busca, pero no registra ni edita', async () => {
    await entrar('Médico');
    await mostrar({ ...LUNA, telefono: null, contactoAlternativo: null });
    expect(html.textContent).toContain('Luna Demo');
    expect(html.textContent).not.toContain('Nuevo paciente');
    expect(html.textContent).not.toContain('Editar');
    await mostrar();
    expect(html.textContent).not.toContain('Registrar paciente');
  });

  it('avisa cuando el contacto no está autorizado', async () => {
    await entrar('Recepcionista');
    await mostrar({
      ...LUNA,
      contactoAlternativo: { ...LUNA.contactoAlternativo!, autorizado: false },
    });
    expect(html.textContent).toContain('falta autorización');
  });

  it('señala cada campo no válido y no envía', async () => {
    await entrar('Recepcionista');
    await pulsar('Nuevo paciente');
    await escribir('numeroIdentificacion', '99');
    await escribir('fechaNacimiento', '2999-01-01');
    await escribir('correo', 'luna');
    await escribir('contactoNombre', 'Marta');
    await pulsar('Guardar paciente');
    expect(error('numeroIdentificacion')).toContain('diez dígitos');
    expect(error('nombres')).toContain('Escribe');
    expect(error('fechaNacimiento')).toContain('futura');
    expect(error('correo')).toContain('formato');
    expect(error('contactoNombre')).toBe('');
    expect(error('contactoTelefono')).toContain('7 a 19');
    expect(error('contactoAutorizado')).toContain('Confirma');
  });

  it('registra sin contacto alternativo y muestra el error si está duplicado', async () => {
    await entrar('Recepcionista');
    await pulsar('Nuevo paciente');
    for (const [id, valor] of Object.entries({
      numeroIdentificacion: '9900000001',
      nombres: ' Luna ',
      apellidos: 'Demo',
      fechaNacimiento: '1990-05-10',
      direccion: 'Calle Demo',
      telefono: '0990000001',
    }))
      await escribir(id, valor);
    await pulsar('Guardar paciente');
    const repetido = api.expectOne({ method: 'POST', url: API });
    expect(repetido.request.body).toEqual({
      tipoIdentificacion: 'Cedula',
      numeroIdentificacion: '9900000001',
      nombres: 'Luna',
      apellidos: 'Demo',
      fechaNacimiento: '1990-05-10',
      direccion: 'Calle Demo',
      telefono: '0990000001',
      correo: null,
      contactoAlternativo: null,
    });
    repetido.flush({ detail: 'Ya existe un paciente.' }, { status: 409, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.open).toBe(true);
    expect(html.querySelector('dialog')!.textContent).toContain('Ya existe un paciente.');
    await pulsar('Guardar paciente');
    api.expectOne({ method: 'POST', url: API }).flush(LUNA);
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.open).toBe(false);
    expect(html.textContent).toContain('Se registró a Luna Demo. Falta su correo.');
  });

  it('edita solo el contacto y no reenvía el alternativo si no cambió', async () => {
    await entrar('Recepcionista');
    await mostrar(LUNA);
    await pulsar('Editar contacto');
    expect(html.querySelector('#paciente-nombres')).toBeNull();
    await escribir('correo', 'luna@example.com');
    await pulsar('Guardar paciente');
    const peticion = api.expectOne({ method: 'PUT', url: API + '/7/contacto' });
    expect(peticion.request.body).toEqual({
      direccion: 'Calle Demo',
      telefono: '0990000001',
      correo: 'luna@example.com',
      contactoAlternativo: null,
    });
    peticion.flush({ ...LUNA, correo: 'luna@example.com', contactoPendiente: false });
    await pagina.whenStable();
    expect(html.textContent).toContain('Se actualizó el contacto de Luna Demo.');
    expect(html.textContent).not.toContain('Contacto pendiente');
  });

  it('al cambiar el contacto alternativo lo envía completo y exige la autorización', async () => {
    await entrar('Recepcionista');
    await mostrar(LUNA);
    await pulsar('Editar contacto');
    await escribir('contactoTelefono', '');
    html.querySelector<HTMLInputElement>('dialog [type=checkbox]')!.click();
    await pulsar('Guardar paciente');
    expect(error('contactoTelefono')).toContain('7 a 19');
    expect(error('contactoAutorizado')).toContain('Confirma');
    await escribir('contactoTelefono', '0990000104');
    html.querySelector<HTMLInputElement>('dialog [type=checkbox]')!.click();
    await pulsar('Guardar paciente');
    const peticion = api.expectOne({ method: 'PUT', url: API + '/7/contacto' });
    expect(peticion.request.body.contactoAlternativo).toEqual({
      nombre: 'Marta',
      telefono: '0990000104',
      autorizado: true,
    });
    peticion.flush({ detail: 'Invalid request content.' }, { status: 400, statusText: 'x' });
    await pagina.whenStable();
    expect(html.querySelector('dialog')!.textContent).toContain('Revisa los valores');
  });
});
