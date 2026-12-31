import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { Rol, Sesion } from '../../core/sesion';

interface Cuenta {
  id: number;
  usuario: string;
  rol: Rol;
  estado: 'ACTIVO' | 'INACTIVO';
}

interface DatosRol {
  nombre: Rol;
  descripcion: string;
}

const API = '/api/v1/usuarios';

/** Cuentas del personal (RF-03, pantallas 14 y 16 del A13). */
@Component({
  selector: 'app-cuentas',
  imports: [ReactiveFormsModule],
  templateUrl: './cuentas.html',
})
export class Cuentas {
  private readonly http = inject(HttpClient);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly miUsuario = inject(Sesion).usuario;
  readonly cuentas = signal<Cuenta[] | null>(null);
  readonly roles = signal<DatosRol[]>([]);
  readonly editando = signal<Cuenta | null>(null);
  readonly aviso = signal('');
  readonly fallo = signal('');
  readonly error = signal('');
  readonly revisado = signal(false);
  readonly guardando = signal(false);

  readonly formulario = new FormGroup({
    usuario: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/^[A-Za-z0-9._-]{3,50}$/)],
    }),
    clave: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8), Validators.maxLength(72)],
    }),
    rol: new FormControl<Rol>('Recepcionista', { nonNullable: true }),
    activa: new FormControl(true, { nonNullable: true }),
  });
  private readonly rolElegido = signal<Rol>('Recepcionista');
  readonly permisos = computed(
    () => this.roles().find((r) => r.nombre === this.rolElegido())?.descripcion,
  );

  constructor() {
    this.formulario.controls.rol.valueChanges.subscribe((r) => this.rolElegido.set(r));
    this.http.get<DatosRol[]>(`${API}/roles`).subscribe({
      next: (r) => this.roles.set(r),
      error: (e) => this.fallo.set(mensaje(e)),
    });
    this.cargar();
  }

  abrir(cuenta: Cuenta | null) {
    this.editando.set(cuenta);
    this.error.set('');
    this.revisado.set(false);
    this.aviso.set('');
    this.formulario.reset({
      usuario: cuenta?.usuario ?? '',
      rol: cuenta?.rol ?? 'Recepcionista',
      activa: cuenta ? cuenta.estado === 'ACTIVO' : true,
    });
    const { usuario, clave } = this.formulario.controls;
    // Al editar solo cambian el rol y el estado.
    for (const campo of [usuario, clave]) {
      if (cuenta) {
        campo.disable();
      } else {
        campo.enable();
      }
    }
    this.dialogo().nativeElement.showModal();
  }

  cerrar() {
    this.dialogo().nativeElement.close();
  }

  invalido(campo: 'usuario' | 'clave') {
    return this.revisado() && this.formulario.controls[campo].invalid;
  }

  guardar() {
    if (this.guardando()) {
      return;
    }
    const { usuario, clave, rol, activa } = this.formulario.getRawValue();
    this.revisado.set(true);
    if (this.formulario.invalid) {
      return;
    }
    const estado = activa ? 'ACTIVO' : 'INACTIVO';
    const cuenta = this.editando();
    this.error.set('');
    this.guardando.set(true);
    (cuenta
      ? this.http.patch<Cuenta>(`${API}/${cuenta.id}`, { rol, estado })
      : this.http.post<Cuenta>(API, { usuario, clave, rol, estado })
    )
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: (c) => {
          this.cerrar();
          this.aviso.set(`Se guardó la cuenta ${c.usuario}.`);
          this.cargar();
        },
        error: (e) => this.error.set(mensaje(e)),
      });
  }

  private cargar() {
    this.http.get<Cuenta[]>(API).subscribe({
      next: (c) => {
        this.fallo.set('');
        this.cuentas.set(c);
      },
      error: (e) => this.fallo.set(mensaje(e)),
    });
  }
}

function mensaje(e: HttpErrorResponse): string {
  return e.status === 0 || e.status >= 500
    ? 'No se pudo conectar con el servidor. Intenta de nuevo.'
    : (e.error?.detail ?? 'No se pudo completar la acción.');
}
