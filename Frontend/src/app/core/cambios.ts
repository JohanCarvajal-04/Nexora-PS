import { CanDeactivateFn } from '@angular/router';
export const hayCambios: CanDeactivateFn<{ puedeSalir(): boolean }> = (pagina) =>
  pagina.puedeSalir();
