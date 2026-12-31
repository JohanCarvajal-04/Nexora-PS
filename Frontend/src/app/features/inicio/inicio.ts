import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideArrowRight, LucideDynamicIcon } from '@lucide/angular';
import { MENU } from '../../core/menu';
import { Sesion } from '../../core/sesion';

@Component({
  selector: 'app-inicio',
  imports: [LucideArrowRight, LucideDynamicIcon, RouterLink],
  templateUrl: './inicio.html',
})
export class Inicio {
  readonly sesion = inject(Sesion);
  // Primero lo que ya se puede usar.
  readonly modulos = computed(() =>
    MENU.filter((o) => o.roles.includes(this.sesion.rol()!)).sort(
      (a, b) => Number(!!b.lista) - Number(!!a.lista),
    ),
  );
}
