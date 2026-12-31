import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { LucideInfo, LucidePencil, LucidePlus, LucideX } from '@lucide/angular';
import { Subscription, finalize } from 'rxjs';
import { BASE } from '../../../entornos/base';
import { mensaje } from '../../core/errores';
import { Aviso } from '../../shared/components/aviso';

type Tipo = 'AUSENCIA' | 'FERIADO' | 'CIERRE';

interface Medico {
  id: number;
  nombres: string;
  apellidos: string;
  estado: 'ACTIVO' | 'INACTIVO';
}

/** Las horas son de Ecuador, sin zona, igual que en los campos de fecha y hora. */
interface Bloqueo {
  id: number;
  tipo: Tipo;
  medico: { id: number; nombre: string } | null;
  inicio: string;
  fin: string;
  motivo: string;
  citasAfectadas: { id: number; medico: string; inicio: string; fin: string }[];
}

const API = BASE + 'bloqueos';

/** Feriados, cierres y ausencias, con las citas que afectan (RF-09, RF-20; A12, SD-03). */
@Component({
  selector: 'app-bloqueos',
  imports: [Aviso, DatePipe, LucideInfo, LucidePencil, LucidePlus, LucideX, ReactiveFormsModule],
  templateUrl: './bloqueos.html',
})
export class Bloqueos {
  private readonly http = inject(HttpClient);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private carga?: Subscription;

  readonly tipos: Record<Tipo, string> = {
    AUSENCIA: 'Ausencia',
    FERIADO: 'Feriado',
    CIERRE: 'Cierre',
  };
  readonly opciones = Object.keys(this.tipos) as Tipo[];
  readonly formato = 'dd/MM/yyyy HH:mm';
  readonly medicos = signal<Medico[]>([]);
  readonly bloqueos = signal<Bloqueo[] | null>(null);
  readonly pasados = signal(false);
  readonly editando = signal<Bloqueo | null>(null);
  readonly aviso = signal('');
  readonly fallo = signal('');
  readonly error = signal('');
  readonly revisado = signal(false);
  readonly guardando = signal(false);

  readonly formulario = new FormGroup({
    tipo: new FormControl<Tipo>('AUSENCIA', { nonNullable: true }),
    medico: new FormControl<number | null>(null),
    inicio: new FormControl('', { nonNullable: true, validators: Validators.required }),
    fin: new FormControl('', { nonNullable: true, validators: Validators.required }),
    motivo: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(200)],
    }),
  });

  constructor() {
    this.http.get<Medico[]>(BASE + 'medicos').subscribe({
      next: (m) => this.medicos.set(m.filter((x) => x.estado === 'ACTIVO')),
      error: (e) => this.fallo.set(mensaje(e)),
    });
    this.cargar();
  }

  alternar() {
    this.pasados.update((p) => !p);
    this.aviso.set('');
    this.bloqueos.set(null);
    this.cargar();
  }

  abrir(bloqueo: Bloqueo | null = null) {
    this.editando.set(bloqueo);
    this.error.set('');
    this.aviso.set('');
    this.revisado.set(false);
    this.formulario.reset({
      tipo: bloqueo?.tipo ?? 'AUSENCIA',
      medico: bloqueo?.medico?.id ?? null,
      inicio: bloqueo?.inicio ?? '',
      fin: bloqueo?.fin ?? '',
      motivo: bloqueo?.motivo ?? '',
    });
    this.dialogo().nativeElement.showModal();
  }

  puedeSalir() {
    return (
      !this.guardando() &&
      (!this.formulario.dirty || confirm('¿Descartar los cambios sin guardar?'))
    );
  }

  descartar() {
    if (this.puedeSalir()) this.cerrar();
  }

  errorMedico() {
    const { tipo, medico } = this.formulario.getRawValue();
    return this.revisado() && !this.editando() && tipo === 'AUSENCIA' && !medico
      ? 'Elige el médico ausente.'
      : '';
  }

  /** Mensaje del final, vacío si es correcto. */
  errorFin() {
    const { inicio, fin } = this.formulario.getRawValue();
    if (!this.revisado()) return '';
    if (!fin) return 'Indica la fecha y hora finales.';
    return inicio && inicio >= fin ? 'Debe ser posterior al inicio.' : '';
  }

  guardar() {
    if (this.guardando()) return;
    this.revisado.set(true);
    if (this.formulario.invalid || this.errorMedico() || this.errorFin()) return;
    const { tipo, medico, inicio, fin, motivo } = this.formulario.getRawValue();
    const bloqueo = this.editando();
    this.error.set('');
    this.guardando.set(true);
    (bloqueo
      ? this.http.patch<Bloqueo>(`${API}/${bloqueo.id}`, { inicio, fin, motivo })
      : this.http.post<Bloqueo>(API, {
          tipo,
          idMedico: tipo === 'AUSENCIA' ? medico : null,
          inicio,
          fin,
          motivo,
        })
    )
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: (b) => {
          this.cerrar();
          this.aviso.set(`Se guardó el bloqueo. ${this.resumen(b)}`);
          this.cargar();
        },
        error: (e) => this.error.set(mensaje(e)),
      });
  }

  resumen(b: Bloqueo) {
    const n = b.citasAfectadas.length;
    if (!n) return 'Sin citas afectadas.';
    return n === 1 ? '1 cita afectada.' : `${n} citas afectadas.`;
  }

  private cerrar() {
    this.formulario.markAsPristine();
    this.dialogo().nativeElement.close();
  }

  private cargar() {
    // Si se cambia rápido de lista, la respuesta anterior ya no cuenta.
    this.carga?.unsubscribe();
    this.fallo.set('');
    this.carga = this.http.get<Bloqueo[]>(API, { params: { pasados: this.pasados() } }).subscribe({
      next: (b) => this.bloqueos.set(b),
      error: (e) => this.fallo.set(mensaje(e)),
    });
  }
}
