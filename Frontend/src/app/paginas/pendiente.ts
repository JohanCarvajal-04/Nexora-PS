import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';

/** Ocupa el lugar de un módulo que todavía no tiene su pantalla. */
@Component({
  selector: 'app-pendiente',
  template: `
    <h1 class="text-2xl font-bold text-slate-900">{{ datos()?.['titulo'] }}</h1>
    <p class="mt-1 text-slate-600">Este módulo todavía no está disponible.</p>
  `,
})
export class Pendiente {
  readonly datos = toSignal(inject(ActivatedRoute).data);
}
