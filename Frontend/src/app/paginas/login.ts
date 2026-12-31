import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { Sesion } from '../nucleo/sesion';

@Component({ selector: 'app-login', imports: [ReactiveFormsModule], templateUrl: './login.html' })
export class Login {
  private readonly sesion = inject(Sesion);
  private readonly router = inject(Router);

  readonly formulario = new FormGroup({
    usuario: new FormControl('', { nonNullable: true, validators: Validators.required }),
    clave: new FormControl('', { nonNullable: true, validators: Validators.required }),
  });
  readonly error = signal('');
  readonly enviando = signal(false);

  ingresar() {
    if (this.enviando()) {
      return;
    }
    if (this.formulario.invalid) {
      this.error.set('Escribe tu usuario y tu contraseña.');
      return;
    }
    const { usuario, clave } = this.formulario.getRawValue();
    this.error.set('');
    this.enviando.set(true);
    this.sesion
      .iniciar(usuario.trim(), clave)
      .pipe(finalize(() => this.enviando.set(false)))
      .subscribe({
        next: () => this.router.navigateByUrl('/'),
        error: (e: HttpErrorResponse) => {
          this.formulario.controls.clave.reset();
          this.error.set(
            e.status === 401 || e.status === 400
              ? 'Usuario o contraseña incorrectos.'
              : 'No se pudo conectar con el servidor. Intenta de nuevo.',
          );
        },
      });
  }
}
