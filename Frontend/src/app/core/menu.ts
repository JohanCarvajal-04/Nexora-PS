import { Rol } from './sesion';

export interface OpcionMenu {
  ruta: string;
  titulo: string;
  roles: Rol[];
}

/** Menú de cada rol según el prototipo (A13). */
export const MENU: OpcionMenu[] = [
  { ruta: 'agenda', titulo: 'Agenda', roles: ['Recepcionista', 'Médico'] },
  { ruta: 'pacientes', titulo: 'Pacientes', roles: ['Recepcionista', 'Médico'] },
  { ruta: 'alertas', titulo: 'Alertas', roles: ['Recepcionista'] },
  { ruta: 'horarios', titulo: 'Horarios y bloqueos', roles: ['Administrador'] },
  { ruta: 'cuentas', titulo: 'Médicos y cuentas', roles: ['Administrador'] },
  { ruta: 'excepciones', titulo: 'Excepciones', roles: ['Administrador'] },
  { ruta: 'reportes', titulo: 'Reportes', roles: ['Administrador'] },
];
