import { Component, inject } from '@angular/core';
import { Sesion } from '../nucleo/sesion';

@Component({
  selector: 'app-inicio',
  template: `
    <h1 class="text-2xl font-bold text-slate-900">Hola, {{ sesion.usuario() }}</h1>
    <p class="mt-1 text-slate-600">Entraste como {{ sesion.rol() }}. Elige una opción del menú.</p>
  `,
})
export class Inicio {
  readonly sesion = inject(Sesion);
}
