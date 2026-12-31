import { Component, computed, input } from '@angular/core';

/** Iniciales de una persona: "ana.morales" muestra AM. */
@Component({
  selector: 'app-avatar',
  host: {
    'aria-hidden': 'true',
    class:
      'grid size-10 shrink-0 place-items-center rounded-full bg-acento text-sm font-bold text-principal ring-2 ring-white',
  },
  template: '{{ iniciales() }}',
})
export class Avatar {
  readonly nombre = input.required<string>();
  readonly iniciales = computed(() => {
    const partes = this.nombre()
      .split(/[\s._-]+/)
      .filter(Boolean);
    const letras = partes.length > 1 ? partes[0][0] + partes[1][0] : this.nombre().slice(0, 2);
    return letras.toUpperCase();
  });
}
