import { PACIENTES } from './pacientes/pacientes';
import { MEDICOS } from './medicos/medicos';
import { HORARIOS } from './horarios/horarios';
import { BLOQUEOS } from './bloqueos/bloqueos';
import { AGENDA } from './agenda/agenda';
import { EXCEPCIONES } from './excepciones/excepciones';
import { ALERTAS } from './alertas/alertas';
import { REPORTES } from './reportes/reportes';
import { Vista } from '../core/recursos';
export const VISTAS: Record<string, Vista> = {
  pacientes: PACIENTES,
  medicos: MEDICOS,
  horarios: HORARIOS,
  bloqueos: BLOQUEOS,
  agenda: AGENDA,
  excepciones: EXCEPCIONES,
  alertas: ALERTAS,
  reportes: REPORTES,
};
