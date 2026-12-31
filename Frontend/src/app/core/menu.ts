import {
  LucideBell,
  LucideCalendarDays,
  LucideChartColumn,
  LucideClock,
  LucideIcon,
  LucideShieldCheck,
  LucideUserCog,
  LucideUsers,
} from '@lucide/angular';
import { Rol } from './sesion';

export interface OpcionMenu {
  ruta: string;
  titulo: string;
  descripcion: string;
  icono: LucideIcon;
  roles: Rol[];
  /** Se marca cuando el módulo ya tiene su pantalla. */
  lista?: boolean;
}

/** Menú de cada rol según el prototipo (A13). */
export const MENU: OpcionMenu[] = [
  {
    ruta: 'agenda',
    titulo: 'Agenda',
    descripcion: 'Citas del día y disponibilidad de los médicos.',
    icono: LucideCalendarDays,
    roles: ['Recepcionista', 'Médico'],
  },
  {
    ruta: 'pacientes',
    titulo: 'Pacientes',
    descripcion: 'Datos de contacto e historial de citas.',
    icono: LucideUsers,
    roles: ['Recepcionista', 'Médico'],
  },
  {
    ruta: 'alertas',
    titulo: 'Alertas',
    descripcion: 'Citas que necesitan atención de recepción.',
    icono: LucideBell,
    roles: ['Recepcionista'],
  },
  {
    ruta: 'horarios',
    titulo: 'Horarios y bloqueos',
    descripcion: 'Horas de atención y ausencias de los médicos.',
    icono: LucideClock,
    roles: ['Administrador'],
  },
  {
    ruta: 'cuentas',
    titulo: 'Médicos y cuentas',
    descripcion: 'Accesos del personal, roles y estado.',
    icono: LucideUserCog,
    roles: ['Administrador'],
    lista: true,
  },
  {
    ruta: 'excepciones',
    titulo: 'Excepciones',
    descripcion: 'Sobrecupos que esperan una decisión.',
    icono: LucideShieldCheck,
    roles: ['Administrador'],
  },
  {
    ruta: 'reportes',
    titulo: 'Reportes',
    descripcion: 'Resultados de la atención por periodo.',
    icono: LucideChartColumn,
    roles: ['Administrador'],
  },
];
