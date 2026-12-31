import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { LucideDynamicIcon } from '@lucide/angular';

/** Ocupa el lugar de un módulo que todavía no tiene su pantalla. */
@Component({
  selector: 'app-pendiente',
  imports: [LucideDynamicIcon, RouterLink],
  template: `
    <div class="aparece mx-auto flex max-w-sm flex-col items-center py-16 text-center">
      <span class="grid size-16 place-items-center rounded-2xl bg-acento text-principal">
        <svg [lucideIcon]="datos()?.['icono']" class="size-8"></svg>
      </span>
      <h1 class="mt-5 text-2xl font-bold tracking-tight text-texto">{{ datos()?.['titulo'] }}</h1>
      <p class="mt-2 text-slate-600">{{ datos()?.['descripcion'] }}</p>
      <p class="mt-1 text-slate-600">Este módulo está en construcción.</p>
      <a routerLink="/" class="boton-claro mt-6">Volver al inicio</a>
    </div>
  `,
})
export class Pendiente {
  readonly datos = toSignal(inject(ActivatedRoute).data);
}
