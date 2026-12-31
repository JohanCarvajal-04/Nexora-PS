import { Routes } from '@angular/router';
import { MENU } from './core/menu';
import { conRol, conSesion, sinSesion } from './core/sesion';
import { Cuentas } from './features/cuentas/cuentas';
import { Inicio } from './features/inicio/inicio';
import { Login } from './features/login/login';
import { Marco } from './core/marco';
import { Pendiente } from './features/pendiente/pendiente';

export const routes: Routes = [
  { path: 'login', component: Login, canActivate: [sinSesion] },
  {
    path: '',
    component: Marco,
    canActivate: [conSesion],
    children: [
      { path: '', component: Inicio, pathMatch: 'full' },
      // Cada módulo pone aquí su ruta, igual que esta, antes de las opciones pendientes.
      {
        path: 'cuentas',
        component: Cuentas,
        canActivate: [conRol],
        data: { roles: ['Administrador'] },
      },
      ...MENU.map((o) => ({
        path: o.ruta,
        component: Pendiente,
        canActivate: [conRol],
        data: { roles: o.roles, titulo: o.titulo },
      })),
    ],
  },
  { path: '**', redirectTo: '' },
];
