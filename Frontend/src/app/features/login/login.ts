import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { LucideArrowRight, LucideEye, LucideEyeOff } from '@lucide/angular';
import { finalize } from 'rxjs';
import { Sesion } from '../../core/sesion';
import { Aviso } from '../../shared/components/aviso';
import { LogoNexora } from '../../shared/components/logo-nexora/logo-nexora';

@Component({
  selector: 'app-login',
  imports: [Aviso, LucideArrowRight, LucideEye, LucideEyeOff, LogoNexora, ReactiveFormsModule],
  templateUrl: './login.html',
})
export class Login {
  private readonly sesion = inject(Sesion);
  private readonly router = inject(Router);

  readonly formulario = new FormGroup({
    usuario: new FormControl('', { nonNullable: true, validators: Validators.required }),
    clave: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });
  readonly error = signal('');
  readonly revisado = signal(false);
  readonly visible = signal(false);
  readonly dibujo = [
    { hora: '08:00', color: 'bg-emerald-500', lugar: 'mr-10' },
    { hora: '09:30', color: 'bg-sky-500', lugar: 'ml-10' },
    { hora: '11:00', color: 'bg-amber-500', lugar: 'mr-10' },
  ];
  readonly enviando = signal(false);

  falta(campo: 'usuario' | 'clave') {
    return this.revisado() && this.formulario.controls[campo].invalid;
  }

  ingresar() {
    if (this.enviando()) {
      return;
    }
    this.error.set('');
    this.revisado.set(true);
    if (this.formulario.invalid) {
      return;
    }
    const { usuario, clave } = this.formulario.getRawValue();
    this.enviando.set(true);
    this.sesion
      .iniciar(usuario.trim(), clave)
      .pipe(finalize(() => this.enviando.set(false)))
      .subscribe({
        next: () => {
          this.formulario.controls.clave.reset();
          this.router.navigateByUrl('/');
        },
        error: (e: HttpErrorResponse) => {
          this.formulario.controls.clave.reset();
          this.revisado.set(false);
          this.error.set(
            e.status === 401 || e.status === 400
              ? 'Usuario o contraseña incorrectos.'
              : 'No se pudo conectar con el servidor. Intenta de nuevo.',
          );
        },
      });
  }
}
