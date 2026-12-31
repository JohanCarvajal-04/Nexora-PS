import { Component } from '@angular/core';

/** Logotipo de NEXORA. Toma el color del texto que lo rodea. */
@Component({
  selector: 'app-marca',
  host: { class: 'flex items-center gap-2.5' },
  template: `
    <span
      class="grid size-9 place-items-center rounded-xl bg-linear-to-br from-sky-500 to-principal shadow-md shadow-principal/30"
      aria-hidden="true"
    >
      <svg viewBox="0 0 24 24" class="size-5 fill-none stroke-white stroke-[2.2]">
        <path d="M4 18V6l8 12V6l8 12V6" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </span>
    <span class="text-xl font-bold tracking-tight">nexora<span class="text-sky-500">.</span></span>
  `,
})
export class Marca {}
