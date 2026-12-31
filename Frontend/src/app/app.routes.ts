import { Routes } from '@angular/router';
import { MENU } from './nucleo/menu';
import { conRol, conSesion, sinSesion } from './nucleo/sesion';
import { Cuentas } from './paginas/cuentas';
import { Inicio } from './paginas/inicio';
import { Login } from './paginas/login';
import { Marco } from './paginas/marco';
import { Pendiente } from './paginas/pendiente';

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
