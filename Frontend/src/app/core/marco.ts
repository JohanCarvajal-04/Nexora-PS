import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { LucideDynamicIcon, LucideHouse, LucideLogOut } from '@lucide/angular';
import { Avatar } from '../shared/components/avatar';
import { Marca } from '../shared/components/marca';
import { MENU } from './menu';
import { Sesion } from './sesion';

/** Menú lateral y espacio donde se muestra cada módulo. */
@Component({
  selector: 'app-marco',
  imports: [
    Avatar,
    LucideDynamicIcon,
    LucideHouse,
    LucideLogOut,
    Marca,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
  ],
  templateUrl: './marco.html',
})
export class Marco {
  readonly sesion = inject(Sesion);
  readonly opciones = computed(() => MENU.filter((o) => o.roles.includes(this.sesion.rol()!)));
  readonly hoy = new Date().toLocaleDateString('es-EC', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });

  salir() {
    // Si la API no responde, igual se borra el token de este navegador.
    this.sesion.cerrar().subscribe({ error: () => undefined });
  }
}
