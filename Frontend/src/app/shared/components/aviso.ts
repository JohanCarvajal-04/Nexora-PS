import { Component, input } from '@angular/core';
import { LucideCircleCheck, LucideCircleX } from '@lucide/angular';

/** Resultado de una acción. El lector de pantalla lo anuncia al aparecer. */
@Component({
  selector: 'app-aviso',
  imports: [LucideCircleCheck, LucideCircleX],
  host: { class: 'block', '[attr.role]': 'tipo() === "error" ? "alert" : "status"' },
  template: `
    @if (texto()) {
      <p
        class="aparece flex items-center gap-2 rounded-xl px-3 py-2.5 text-sm font-medium"
        [class]="tipo() === 'error' ? 'bg-error-suave text-error' : 'bg-exito-suave text-exito'"
      >
        @if (tipo() === 'error') {
          <svg lucideCircleX class="size-4 shrink-0"></svg>
        } @else {
          <svg lucideCircleCheck class="size-4 shrink-0"></svg>
        }
        {{ texto() }}
      </p>
    }
  `,
})
export class Aviso {
  readonly tipo = input.required<'exito' | 'error'>();
  readonly texto = input.required<string>();
}
