import { Component, input } from '@angular/core';
@Component({
  selector: 'app-logo-nexora',
  templateUrl: './logo-nexora.html',
  styleUrl: './logo-nexora.css',
})
export class LogoNexora {
  readonly animado = input(false);
}
