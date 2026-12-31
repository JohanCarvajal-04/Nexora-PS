import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MENU } from '../nucleo/menu';
import { Sesion } from '../nucleo/sesion';

/** Menú lateral y espacio donde se muestra cada módulo. */
@Component({
  selector: 'app-marco',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './marco.html',
})
export class Marco {
  readonly sesion = inject(Sesion);
  readonly opciones = computed(() => MENU.filter((o) => o.roles.includes(this.sesion.rol()!)));

  salir() {
    // Si la API no responde, igual se borra el token de este navegador.
    this.sesion.cerrar().subscribe({ error: () => {} });
  }
}
