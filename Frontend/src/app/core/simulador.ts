import { HttpInterceptorFn, HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { of, delay, throwError } from 'rxjs';
import { Registro } from './recursos';
import { fechaLocal } from '../shared/components/panel/formulario';
/** Solo se importa en la configuración de desarrollo. */
const HOY = fechaLocal();
const DATOS: Record<string, Registro[]> = {
  pacientes: [
    {
      id: '1',
      titulo: 'Luna Ejemplo',
      detalle: 'Cédula ••••0000',
      estado: 'Contacto pendiente',
      valores: {
        tipoIdentificacion: 'Cédula',
        numeroIdentificacion: '0000000000',
        nombres: 'Luna',
        apellidos: 'Ejemplo',
        direccion: 'Vía de prueba',
        telefono: '0000000000',
      },
    },
  ],
  agenda: [
    {
      id: '1',
      titulo: 'Luna Ejemplo',
      detalle: HOY + ' · 10:00 – 10:30 · Dra. Demo',
      estado: 'Programada',
      valores: { fecha: HOY, inicio: '10:00', fin: '10:30', medico: 'Dra. Demo' },
    },
  ],
  alertas: [
    {
      id: '1',
      titulo: 'Sin confirmación',
      detalle: 'Luna Ejemplo · ' + HOY,
      estado: 'Pendiente',
      valores: {},
    },
  ],
  reportes: [
    {
      id: '1',
      titulo: 'Dra. Demo · ' + HOY,
      detalle: 'Atendidas 4 · Canceladas 1 · Inasistencias 2',
      valores: { fecha: HOY },
    },
  ],
};
const ENLACES = new Map<string, string>();
function responder(body: unknown) {
  return of(new HttpResponse({ body })).pipe(delay(250));
}
function conflicto() {
  return throwError(() => new HttpErrorResponse({ status: 409 }));
}
function construirFila(
  recurso: string,
  id: string,
  v: Record<string, string>,
  anterior?: Registro,
): Registro {
  const persona = [v['nombres'], v['apellidos']].join(' ').trim();
  const medico = v['medico'] || 'Mi agenda';
  const hora = [v['fecha'] || v['dia'], v['inicio'], v['fin']].join(' · ');
  const fila = { id, valores: v, titulo: persona || medico, detalle: hora, estado: v['estado'] };
  switch (recurso) {
    case 'pacientes':
      return {
        ...fila,
        detalle: v['tipoIdentificacion'] + ' ••••' + v['numeroIdentificacion'].slice(-4),
        estado: v['correo'] ? '' : 'Contacto pendiente',
      };
    case 'medicos':
      return { ...fila, detalle: v['especialidad'] };
    case 'bloqueos':
      return {
        ...fila,
        titulo: v['tipo'] + ' · ' + (v['medico'] || 'General'),
        detalle: v['desde'] + ' — ' + v['hasta'],
      };
    case 'agenda':
      return {
        ...fila,
        titulo: v['paciente'] || anterior?.titulo || '',
        detalle: hora + ' · ' + medico,
        estado: v['accion'] === 'Cancelar' ? 'Cancelada' : v['asistencia'] || 'Programada',
      };
    case 'excepciones':
      return { ...fila, estado: v['respuesta'] || 'Pendiente' };
    case 'alertas':
      return { ...anterior!, estado: 'Gestionada' };
    default:
      return fila;
  }
}
export const simular: HttpInterceptorFn = (peticion, siguiente) => {
  if (
    !peticion.url.startsWith('/api/v1/') ||
    /^\/api\/v1\/(auth|usuarios)(\/|$)/.test(peticion.url)
  )
    return siguiente(peticion);
  const [recurso, id] = peticion.url.slice(8).split('/');
  if (
    ![
      'enlaces',
      'pacientes',
      'medicos',
      'agenda',
      'horarios',
      'bloqueos',
      'excepciones',
      'alertas',
      'reportes',
    ].includes(recurso)
  )
    return siguiente(peticion);
  const v = peticion.body as Record<string, string>;
  if (recurso === 'enlaces') {
    const codigo = v['codigo'];
    const estado =
      ENLACES.get(codigo) ??
      (['valido', 'utilizado', 'revocado', 'vencido'].includes(codigo) ? codigo : 'invalido');
    if (estado !== 'valido') return responder({ estado });
    if (v['decision']) {
      ENLACES.set(codigo, 'utilizado');
      return responder({ estado: v['decision'] === 'confirmar' ? 'Confirmada' : 'Cancelada' });
    }
    return responder({ estado, detalle: HOY + ' · 10:00 · Consultorio de prueba' });
  }
  const filas = (DATOS[recurso] ??= []);
  if (peticion.method === 'GET') return responder([...filas]);
  const anterior = filas.find((f) => f.id === id);
  if (id && !anterior) return conflicto();
  if (
    recurso === 'pacientes' &&
    filas.some(
      (f) =>
        f.id !== id &&
        f.valores['tipoIdentificacion'] === v['tipoIdentificacion'] &&
        f.valores['numeroIdentificacion'] === v['numeroIdentificacion'],
    )
  )
    return conflicto();
  const fila = construirFila(
    recurso,
    id ?? String(filas.length + 1),
    { ...anterior?.valores, ...v },
    anterior,
  );
  DATOS[recurso] = [fila, ...filas.filter((f) => f.id !== id)];
  return responder(fila);
};
