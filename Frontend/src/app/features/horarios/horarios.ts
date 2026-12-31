import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideInfo, LucidePlus, LucideX } from '@lucide/angular';
import { Subscription, finalize, forkJoin } from 'rxjs';
import { BASE } from '../../../entornos/base';
import { mensaje } from '../../core/errores';
import { Aviso } from '../../shared/components/aviso';

interface Medico {
  id: number;
  nombres: string;
  apellidos: string;
  estado: 'ACTIVO' | 'INACTIVO';
}

interface Franja {
  id: number;
  dia: number;
  inicio: string;
  fin: string;
  estado: 'ACTIVO' | 'INACTIVO';
}

interface Duracion {
  idTipo: number;
  tipo: string;
  minutos: number | null;
}

/** Duración con su control de entrada. */
interface Fila extends Duracion {
  control: FormControl<number | null>;
}

const API = BASE + 'medicos';
const MINUTOS = [
  Validators.required,
  Validators.pattern(/^\d+$/),
  Validators.min(1),
  Validators.max(1440),
];

/** Franjas de atención y duración de las consultas (RF-08; A12, SD-13). */
@Component({
  selector: 'app-horarios',
  imports: [Aviso, LucideInfo, LucidePlus, LucideX, ReactiveFormsModule],
  templateUrl: './horarios.html',
})
export class Horarios {
  private readonly http = inject(HttpClient);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private carga?: Subscription;

  /** El índice 0 es el día 1 de la API. */
  readonly dias = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];
  readonly medicos = signal<Medico[] | null>(null);
  readonly elegido = signal<number | null>(null);
  readonly franjas = signal<Franja[] | null>(null);
  readonly duraciones = signal<Fila[]>([]);
  readonly verInactivas = signal(false);
  readonly editando = signal<Franja | null>(null);
  readonly aviso = signal('');
  readonly fallo = signal('');
  readonly error = signal('');
  readonly revisado = signal(false);
  readonly guardando = signal(false);

  readonly formulario = new FormGroup({
    dia: new FormControl(1, { nonNullable: true }),
    inicio: new FormControl('', { nonNullable: true, validators: Validators.required }),
    fin: new FormControl('', { nonNullable: true, validators: Validators.required }),
    activa: new FormControl(true, { nonNullable: true }),
  });

  readonly inactivas = computed(
    () => (this.franjas() ?? []).filter((f) => f.estado === 'INACTIVO').length,
  );
  readonly semana = computed(() =>
    this.dias.map((nombre, i) => ({
      nombre,
      dia: i + 1,
      franjas: (this.franjas() ?? []).filter(
        (f) => f.dia === i + 1 && (f.estado === 'ACTIVO' || this.verInactivas()),
      ),
    })),
  );
  /** Lo que impide ofrecer citas con este médico. */
  readonly falta = computed(() => {
    const franjas = this.franjas();
    if (!franjas) return '';
    const faltas = this.duraciones()
      .filter((d) => !d.minutos)
      .map((d) => `la duración de ${d.tipo}`);
    if (!franjas.some((f) => f.estado === 'ACTIVO')) faltas.unshift('una franja activa');
    return faltas.join(', ');
  });

  constructor() {
    this.http.get<Medico[]>(API).subscribe({
      next: (m) => this.medicos.set(m),
      error: (e) => this.fallo.set(mensaje(e)),
    });
  }

  elegir(lista: HTMLSelectElement) {
    if (!this.puedeSalir()) {
      lista.value = String(this.elegido() ?? '');
      return;
    }
    this.elegido.set(Number(lista.value));
    this.franjas.set(null);
    this.duraciones.set([]);
    this.verInactivas.set(false);
    this.aviso.set('');
    this.cargar();
  }

  abrir(dia: number, franja: Franja | null = null) {
    this.editando.set(franja);
    this.error.set('');
    this.aviso.set('');
    this.revisado.set(false);
    // Una franja nueva repite las últimas horas: suele ser la misma jornada en otro día.
    const { inicio, fin } = this.formulario.getRawValue();
    this.formulario.reset({
      dia,
      inicio: franja?.inicio ?? inicio,
      fin: franja?.fin ?? fin,
      activa: franja?.estado !== 'INACTIVO',
    });
    this.dialogo().nativeElement.showModal();
  }

  puedeSalir() {
    const cambios = this.formulario.dirty || this.duraciones().some((d) => d.control.dirty);
    return !this.guardando() && (!cambios || confirm('¿Descartar los cambios sin guardar?'));
  }

  descartar() {
    if (this.guardando()) return;
    if (!this.formulario.dirty || confirm('¿Descartar los cambios de la franja?')) this.cerrar();
  }

  /** Mensaje de la hora final, vacío si es correcta. */
  errorFin() {
    const { inicio, fin } = this.formulario.getRawValue();
    if (!this.revisado()) return '';
    if (!fin) return 'Indica la hora final.';
    return inicio && inicio >= fin ? 'Debe ser posterior a la hora inicial.' : '';
  }

  guardar() {
    if (this.guardando()) return;
    this.revisado.set(true);
    if (this.formulario.invalid || this.errorFin()) return;
    const { dia, inicio, fin, activa } = this.formulario.getRawValue();
    const franja = this.editando();
    const ruta = `${API}/${this.elegido()}/horarios`;
    this.error.set('');
    this.guardando.set(true);
    (franja
      ? this.http.patch<Franja>(`${ruta}/${franja.id}`, {
          dia,
          inicio,
          fin,
          estado: activa ? 'ACTIVO' : 'INACTIVO',
        })
      : this.http.post<Franja>(ruta, { dia, inicio, fin })
    )
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: (f) => {
          this.cerrar();
          this.franjas.update((lista) =>
            [...(lista ?? []).filter((x) => x.id !== f.id), f].sort((a, b) =>
              a.inicio.localeCompare(b.inicio),
            ),
          );
          this.aviso.set(`Se guardó la franja del ${this.dias[f.dia - 1].toLowerCase()}.`);
        },
        error: (e) => this.error.set(mensaje(e)),
      });
  }

  guardarDuracion(fila: Fila) {
    fila.control.markAsTouched();
    if (this.guardando() || fila.control.invalid) return;
    this.aviso.set('');
    this.fallo.set('');
    this.guardando.set(true);
    this.http
      .put<Duracion>(`${API}/${this.elegido()}/duraciones/${fila.idTipo}`, {
        minutos: fila.control.value,
      })
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: (d) => {
          fila.control.reset(d.minutos);
          this.duraciones.update((lista) =>
            lista.map((x) => (x.idTipo === d.idTipo ? { ...x, minutos: d.minutos } : x)),
          );
          this.aviso.set(`${d.tipo}: ${d.minutos} minutos.`);
        },
        error: (e) => this.fallo.set(mensaje(e)),
      });
  }

  private cerrar() {
    this.formulario.markAsPristine();
    this.dialogo().nativeElement.close();
  }

  private cargar() {
    const ruta = `${API}/${this.elegido()}`;
    // Si se cambia rápido de médico, la respuesta del anterior ya no cuenta.
    this.carga?.unsubscribe();
    this.fallo.set('');
    this.carga = forkJoin({
      franjas: this.http.get<Franja[]>(`${ruta}/horarios`),
      duraciones: this.http.get<Duracion[]>(`${ruta}/duraciones`),
    }).subscribe({
      next: ({ franjas, duraciones }) => {
        this.franjas.set(franjas);
        this.duraciones.set(
          duraciones.map((d) => ({ ...d, control: new FormControl(d.minutos, MINUTOS) })),
        );
      },
      error: (e) => this.fallo.set(mensaje(e)),
    });
  }
}
