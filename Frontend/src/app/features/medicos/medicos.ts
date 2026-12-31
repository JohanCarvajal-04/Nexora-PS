import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  LucideInfo,
  LucideLink,
  LucidePencil,
  LucidePlus,
  LucideSearch,
  LucideStethoscope,
  LucideX,
} from '@lucide/angular';
import { finalize } from 'rxjs';
import { BASE } from '../../../entornos/base';
import { mensaje } from '../../core/errores';
import { Avatar } from '../../shared/components/avatar';
import { Aviso } from '../../shared/components/aviso';

interface Especialidad {
  id: number;
  nombre: string;
}

interface Medico {
  id: number;
  nombres: string;
  apellidos: string;
  especialidad: Especialidad;
  estado: 'ACTIVO' | 'INACTIVO';
  cuenta: { id: number; usuario: string } | null;
}

interface Cuenta {
  id: number;
  usuario: string;
  rol: string;
  estado: 'ACTIVO' | 'INACTIVO';
}

const API = BASE + 'medicos';
const ESPECIALIDADES = BASE + 'especialidades';
const CON_TEXTO = [Validators.required, Validators.pattern(/\S/), Validators.maxLength(80)];

/** Médicos, especialidades y vínculo con la cuenta (RF-07; A12, SD-13). */
@Component({
  selector: 'app-medicos',
  imports: [
    Avatar,
    Aviso,
    LucideInfo,
    LucideLink,
    LucidePencil,
    LucidePlus,
    LucideSearch,
    LucideStethoscope,
    LucideX,
    ReactiveFormsModule,
  ],
  templateUrl: './medicos.html',
})
export class Medicos {
  private readonly http = inject(HttpClient);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private readonly dialogoCuenta =
    viewChild.required<ElementRef<HTMLDialogElement>>('dialogoCuenta');

  readonly medicos = signal<Medico[] | null>(null);
  readonly especialidades = signal<Especialidad[]>([]);
  readonly cuentas = signal<Cuenta[] | null>(null);
  readonly busqueda = signal('');
  readonly filtroEspecialidad = signal('');
  readonly elegido = signal<Medico | null>(null);
  readonly agregando = signal(false);
  readonly aviso = signal('');
  readonly fallo = signal('');
  readonly error = signal('');
  readonly errorEspecialidad = signal('');
  readonly revisado = signal(false);
  readonly guardando = signal(false);

  readonly formulario = new FormGroup({
    nombres: new FormControl('', { nonNullable: true, validators: CON_TEXTO }),
    apellidos: new FormControl('', { nonNullable: true, validators: CON_TEXTO }),
    idEspecialidad: new FormControl<number | null>(null, Validators.required),
    activo: new FormControl(true, { nonNullable: true }),
  });
  readonly nuevaEspecialidad = new FormControl('', { nonNullable: true, validators: CON_TEXTO });
  readonly cuenta = new FormControl<number | null>(null, Validators.required);

  readonly visibles = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    const especialidad = this.filtroEspecialidad();
    return (this.medicos() ?? []).filter(
      (m) =>
        nombre(m).toLowerCase().includes(texto) &&
        (!especialidad || String(m.especialidad.id) === especialidad),
    );
  });
  readonly resumen = computed(() => {
    const medicos = this.medicos() ?? [];
    const activos = medicos.filter((m) => m.estado === 'ACTIVO').length;
    return [
      { nombre: 'Médicos', total: medicos.length, color: 'bg-principal' },
      { nombre: 'Activos', total: activos, color: 'bg-emerald-600' },
      { nombre: 'Inactivos', total: medicos.length - activos, color: 'bg-slate-400' },
      {
        nombre: 'Sin cuenta',
        total: medicos.filter((m) => !m.cuenta).length,
        color: 'bg-amber-500',
      },
    ];
  });
  /** Cuentas activas con rol Médico que todavía no usa nadie. */
  readonly libres = computed(() => {
    const usadas = new Set((this.medicos() ?? []).map((m) => m.cuenta?.id));
    return (this.cuentas() ?? []).filter(
      (c) => c.rol === 'Médico' && c.estado === 'ACTIVO' && !usadas.has(c.id),
    );
  });
  readonly nombre = nombre;

  constructor() {
    this.http.get<Especialidad[]>(ESPECIALIDADES).subscribe({
      next: (e) => this.especialidades.set(e),
      error: (e) => this.fallo.set(mensaje(e)),
    });
    this.cargar();
  }

  abrir(medico: Medico | null) {
    this.preparar(medico);
    this.agregando.set(false);
    this.errorEspecialidad.set('');
    this.nuevaEspecialidad.reset();
    this.formulario.reset({
      nombres: medico?.nombres ?? '',
      apellidos: medico?.apellidos ?? '',
      idEspecialidad: medico?.especialidad.id ?? null,
      activo: medico ? medico.estado === 'ACTIVO' : true,
    });
    this.dialogo().nativeElement.showModal();
  }

  abrirCuenta(medico: Medico) {
    this.preparar(medico);
    this.cuenta.reset();
    this.cuentas.set(null);
    this.http.get<Cuenta[]>(BASE + 'usuarios').subscribe({
      next: (c) => this.cuentas.set(c),
      error: (e) => this.error.set(mensaje(e)),
    });
    this.dialogoCuenta().nativeElement.showModal();
  }

  puedeSalir() {
    const cambios = this.formulario.dirty || this.nuevaEspecialidad.dirty || this.cuenta.dirty;
    return !this.guardando() && (!cambios || confirm('¿Descartar los cambios del médico?'));
  }

  descartar() {
    if (this.puedeSalir()) this.cerrar();
  }

  invalido(campo: 'nombres' | 'apellidos' | 'idEspecialidad') {
    return this.revisado() && this.formulario.controls[campo].invalid;
  }

  agregarEspecialidad() {
    if (this.guardando()) return;
    if (this.nuevaEspecialidad.invalid) {
      this.errorEspecialidad.set('Escribe el nombre de la especialidad.');
      return;
    }
    this.errorEspecialidad.set('');
    this.guardando.set(true);
    this.http
      .post<Especialidad>(ESPECIALIDADES, { nombre: this.nuevaEspecialidad.value.trim() })
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: (e) => {
          this.especialidades.update((lista) =>
            [...lista, e].sort((a, b) => a.nombre.localeCompare(b.nombre)),
          );
          this.formulario.controls.idEspecialidad.setValue(e.id);
          this.formulario.controls.idEspecialidad.markAsDirty();
          this.nuevaEspecialidad.reset();
          this.agregando.set(false);
        },
        error: (e) => this.errorEspecialidad.set(mensaje(e)),
      });
  }

  guardar() {
    if (this.guardando()) return;
    this.revisado.set(true);
    if (this.formulario.invalid) return;
    const { nombres, apellidos, idEspecialidad, activo } = this.formulario.getRawValue();
    const datos = {
      nombres: nombres.trim(),
      apellidos: apellidos.trim(),
      idEspecialidad,
      estado: activo ? 'ACTIVO' : 'INACTIVO',
    };
    const medico = this.elegido();
    this.enviar(
      medico
        ? this.http.patch<Medico>(`${API}/${medico.id}`, datos)
        : this.http.post<Medico>(API, datos),
      (m) => `Se guardó el médico ${nombre(m)}.`,
    );
  }

  vincular() {
    if (this.guardando()) return;
    this.revisado.set(true);
    if (this.cuenta.invalid) return;
    this.enviar(
      this.http.put<Medico>(`${API}/${this.elegido()!.id}/cuenta`, {
        idUsuario: this.cuenta.value,
      }),
      (m) => `Se vinculó la cuenta ${m.cuenta?.usuario} con ${nombre(m)}.`,
    );
  }

  private preparar(medico: Medico | null) {
    this.elegido.set(medico);
    this.error.set('');
    this.aviso.set('');
    this.revisado.set(false);
  }

  private enviar(
    peticion: ReturnType<typeof this.http.post<Medico>>,
    exito: (m: Medico) => string,
  ) {
    this.error.set('');
    this.guardando.set(true);
    peticion.pipe(finalize(() => this.guardando.set(false))).subscribe({
      next: (m) => {
        this.cerrar();
        this.aviso.set(exito(m));
        this.cargar();
      },
      error: (e) => this.error.set(mensaje(e)),
    });
  }

  private cerrar() {
    this.formulario.markAsPristine();
    this.nuevaEspecialidad.reset();
    this.cuenta.reset();
    this.dialogo().nativeElement.close();
    this.dialogoCuenta().nativeElement.close();
  }

  private cargar() {
    this.http.get<Medico[]>(API).subscribe({
      next: (m) => {
        this.fallo.set('');
        this.medicos.set(m);
      },
      error: (e) => this.fallo.set(mensaje(e)),
    });
  }
}

function nombre(m: Medico) {
  return `${m.nombres} ${m.apellidos}`;
}
