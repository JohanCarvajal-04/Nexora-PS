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
    lista: true,
    ruta: 'agenda',
    titulo: 'Agenda',
    descripcion: 'Citas del día y disponibilidad de los médicos.',
    icono: LucideCalendarDays,
    roles: ['Recepcionista', 'Médico'],
  },
  {
    lista: true,
    ruta: 'pacientes',
    titulo: 'Pacientes',
    descripcion: 'Datos de contacto e historial de citas.',
    icono: LucideUsers,
    roles: ['Recepcionista', 'Médico'],
  },
  {
    lista: true,
    ruta: 'alertas',
    titulo: 'Alertas',
    descripcion: 'Citas que necesitan seguimiento.',
    icono: LucideBell,
    roles: ['Recepcionista', 'Médico'],
  },
  {
    lista: true,
    ruta: 'medicos',
    titulo: 'Médicos',
    descripcion: 'Especialidades y estado de atención.',
    icono: LucideUsers,
    roles: ['Administrador'],
  },
  {
    lista: true,
    ruta: 'bloqueos',
    titulo: 'Bloqueos',
    descripcion: 'Ausencias, feriados y cierres.',
    icono: LucideCalendarDays,
    roles: ['Administrador'],
  },
  {
    lista: true,
    ruta: 'horarios',
    titulo: 'Horarios',
    descripcion: 'Horas de atención y duración de las consultas.',
    icono: LucideClock,
    roles: ['Administrador'],
  },
  {
    lista: true,
    ruta: 'cuentas',
    titulo: 'Cuentas',
    descripcion: 'Accesos del personal, roles y estado.',
    icono: LucideUserCog,
    roles: ['Administrador'],
  },
  {
    lista: true,
    ruta: 'excepciones',
    titulo: 'Excepciones',
    descripcion: 'Solicitud y resolución de sobrecupos.',
    icono: LucideShieldCheck,
    roles: ['Administrador', 'Médico', 'Recepcionista'],
  },
  {
    lista: true,
    ruta: 'reportes',
    titulo: 'Reportes',
    descripcion: 'Resultados de la atención por periodo.',
    icono: LucideChartColumn,
    roles: ['Administrador'],
  },
];
