import { BASE } from '../../../entornos/base';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  LucideCircleCheck,
  LucideDynamicIcon,
  LucideHeadset,
  LucideIcon,
  LucideInfo,
  LucidePencil,
  LucidePlus,
  LucideSearch,
  LucideShieldCheck,
  LucideStethoscope,
  LucideUsers,
  LucideX,
} from '@lucide/angular';
import { finalize } from 'rxjs';
import { Rol, Sesion } from '../../core/sesion';
import { Avatar } from '../../shared/components/avatar';
import { Aviso } from '../../shared/components/aviso';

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

const API = BASE + 'usuarios';

/** Cuentas del personal (RF-03, pantallas 14 y 16 del A13). */
@Component({
  selector: 'app-cuentas',
  imports: [
    Avatar,
    Aviso,
    LucideCircleCheck,
    LucideDynamicIcon,
    LucideInfo,
    LucidePencil,
    LucidePlus,
    LucideSearch,
    LucideUsers,
    LucideX,
    ReactiveFormsModule,
  ],
  templateUrl: './cuentas.html',
})
export class Cuentas {
  private readonly http = inject(HttpClient);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly miUsuario = inject(Sesion).usuario;
  readonly cuentas = signal<Cuenta[] | null>(null);
  readonly roles = signal<DatosRol[]>([]);
  readonly busqueda = signal('');
  readonly filtroRol = signal('');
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
  readonly iconos: Record<Rol, LucideIcon> = {
    Administrador: LucideShieldCheck,
    Recepcionista: LucideHeadset,
    Médico: LucideStethoscope,
  };
  readonly visibles = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    const rol = this.filtroRol();
    return (this.cuentas() ?? []).filter(
      (c) => c.usuario.toLowerCase().includes(texto) && (!rol || c.rol === rol),
    );
  });
  readonly resumen = computed(() => {
    const cuentas = this.cuentas() ?? [];
    const activas = cuentas.filter((c) => c.estado === 'ACTIVO');
    const medicos = activas.filter((c) => c.rol === 'Médico');
    return [
      { nombre: 'Cuentas', total: cuentas.length, color: 'bg-principal' },
      { nombre: 'Activas', total: activas.length, color: 'bg-emerald-600' },
      { nombre: 'Inactivas', total: cuentas.length - activas.length, color: 'bg-slate-400' },
      { nombre: 'Médicos activos', total: medicos.length, color: 'bg-sky-400' },
    ];
  });

  constructor() {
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

  puedeSalir() {
    return (
      !this.guardando() &&
      (!this.formulario.dirty || confirm('¿Descartar los cambios de la cuenta?'))
    );
  }
  descartar() {
    if (this.puedeSalir()) this.cerrar();
  }
  cerrar() {
    this.formulario.markAsPristine();
    this.formulario.controls.clave.reset();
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
