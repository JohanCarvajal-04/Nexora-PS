import { Routes } from '@angular/router';
import { MENU } from './core/menu';
import { conRol, conSesion, sinSesion } from './core/sesion';
import { Cuentas } from './features/cuentas/cuentas';
import { Inicio } from './features/inicio/inicio';
import { Login } from './features/login/login';
import { Marco } from './core/marco';
import { hayCambios } from './core/cambios';

export const routes: Routes = [
  {
    path: 'confirmar',
    loadComponent: () => import('./features/confirmacion/confirmacion').then((m) => m.Confirmacion),
  },
  { path: 'login', component: Login, canActivate: [sinSesion] },
  {
    path: '',
    component: Marco,
    canActivate: [conSesion],
    children: [
      { path: '', component: Inicio, pathMatch: 'full' },
      {
        path: 'cuentas',
        component: Cuentas,
        canDeactivate: [hayCambios],
        canActivate: [conRol],
        data: { roles: ['Administrador'] },
      },
      {
        path: 'medicos',
        loadComponent: () => import('./features/medicos/medicos').then((m) => m.Medicos),
        canDeactivate: [hayCambios],
        canActivate: [conRol],
        data: { roles: ['Administrador'] },
      },
      {
        path: 'horarios',
        loadComponent: () => import('./features/horarios/horarios').then((m) => m.Horarios),
        canDeactivate: [hayCambios],
        canActivate: [conRol],
        data: { roles: ['Administrador'] },
      },
      {
        path: 'bloqueos',
        loadComponent: () => import('./features/bloqueos/bloqueos').then((m) => m.Bloqueos),
        canDeactivate: [hayCambios],
        canActivate: [conRol],
        data: { roles: ['Administrador'] },
      },
      {
        path: 'pacientes',
        loadComponent: () => import('./features/pacientes/pacientes').then((m) => m.Pacientes),
        canDeactivate: [hayCambios],
        canActivate: [conRol],
        data: { roles: ['Recepcionista', 'Médico'] },
      },
      ...MENU.filter(
        (o) => !['cuentas', 'medicos', 'horarios', 'bloqueos', 'pacientes'].includes(o.ruta),
      ).map((o) => ({
        path: o.ruta,
        loadComponent: () => import('./shared/components/panel/panel').then((m) => m.Panel),
        canDeactivate: [hayCambios],
        canActivate: [conRol],
        data: { ...o, recurso: o.ruta },
      })),
    ],
  },
  { path: '**', redirectTo: '' },
];
