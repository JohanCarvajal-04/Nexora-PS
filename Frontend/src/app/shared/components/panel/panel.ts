import { LucidePlus } from '@lucide/angular';
import { Component, ElementRef, HostListener, inject, signal, viewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { Campo, Registro, Recursos } from '../../../core/recursos';
import { Sesion } from '../../../core/sesion';
import { explicar } from '../../../core/errores';
import { VISTAS } from '../../../features/vistas';
import { SIMULADO } from '../../../../entornos/entorno';
import { construir, validar, fechaLocal } from './formulario';
@Component({
  selector: 'app-panel',
  imports: [ReactiveFormsModule, LucidePlus],
  templateUrl: './panel.html',
  styleUrl: './panel.css',
})
export class Panel {
  private datos = inject(ActivatedRoute).snapshot.data;
  private api = inject(Recursos);
  private dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('modal');
  readonly recurso: string = this.datos['recurso'];
  readonly titulo: string = this.datos['titulo'];
  readonly vista = VISTAS[this.recurso];
  readonly rol = inject(Sesion).rol();
  readonly simulado = SIMULADO;
  readonly agenda = this.recurso === 'agenda';
  readonly informes = this.recurso === 'reportes';
  readonly soloLectura = this.recurso === 'pacientes' && this.rol === 'Médico';
  readonly buscar = new FormControl('', { nonNullable: true });
  readonly fecha = new FormControl(fechaLocal(), { nonNullable: true });
  readonly hasta = new FormControl(fechaLocal(), { nonNullable: true });
  readonly semana = signal(false);
  readonly filas = signal<Registro[]>([]);
  readonly carga = signal(false);
  readonly guardando = signal(false);
  readonly fallo = signal('');
  readonly error = signal('');
  readonly aviso = signal('');
  accion = '';
  seleccion?: Registro;
  campos: Campo[] = [];
  formulario = construir([], {});
  constructor() {
    this.cargar();
  }
  cargar() {
    this.fallo.set('');
    this.carga.set(true);
    this.api
      .listar(this.recurso)
      .pipe(finalize(() => this.carga.set(false)))
      .subscribe({
        next: (filas) => this.filas.set(filas),
        error: (e) => this.fallo.set(explicar(e)),
      });
  }
  periodo() {
    const dia = new Date(this.fecha.value + 'T12:00:00');
    if (!this.fecha.value || !Number.isFinite(dia.getTime())) return [];
    return Array.from({ length: this.semana() ? 7 : 1 }, (_, indice) => {
      const fecha = new Date(dia);
      fecha.setDate(dia.getDate() + indice);
      return fechaLocal(fecha);
    });
  }
  resultados() {
    const texto = this.buscar.value.trim().toLowerCase();
    return this.filas()
      .filter((f) => {
        const v = f.valores;
        const incluye = (f.titulo + ' ' + f.detalle + ' ' + (v['numeroIdentificacion'] ?? ''))
          .toLowerCase()
          .includes(texto);
        if (this.agenda) return incluye && this.periodo().includes(v['fecha']);
        if (this.informes)
          return incluye && v['fecha'] >= this.fecha.value && v['fecha'] <= this.hasta.value;
        return incluye;
      })
      .sort((a, b) => a.detalle.localeCompare(b.detalle));
  }
  acciones(f: Registro) {
    if (this.soloLectura) return [];
    if (this.agenda && !['Programada', 'Confirmada'].includes(f.estado ?? '')) return [];
    if (
      this.recurso === 'excepciones' &&
      (this.rol !== 'Administrador' || f.estado !== 'Pendiente')
    )
      return [];
    if (this.recurso === 'alertas' && f.estado === 'Gestionada') return [];
    return Object.keys(this.vista.acciones ?? {});
  }
  abrir(accion: string, fila?: Registro) {
    this.accion = accion;
    this.seleccion = fila;
    this.error.set('');
    this.aviso.set('');
    this.campos = (fila ? (this.vista.acciones?.[accion] ?? []) : this.vista.campos).filter(
      (c) => !(this.rol === 'Médico' && c.clave === 'medico'),
    );
    this.formulario = construir(this.campos, fila?.valores ?? { fecha: this.fecha.value });
    this.dialogo().nativeElement.showModal();
  }
  visible(campo: Campo) {
    return (
      campo.clave !== 'medico' ||
      this.recurso !== 'bloqueos' ||
      this.formulario.get('tipo')?.value === 'Ausencia'
    );
  }
  mensaje(campo: Campo) {
    const control = this.formulario.get(campo.clave);
    if (!control?.touched || control.valid) return '';
    if (control.hasError('aviso')) return String(control.getError('aviso'));
    if (control.hasError('required')) return 'Completa este campo.';
    if (campo.tipo === 'tel') return 'Escribe de 7 a 19 dígitos, sin espacios.';
    if (campo.tipo === 'email') return 'Usa el formato nombre@dominio.com.';
    if (campo.tipo === 'number') return 'Indica minutos enteros mayores que cero.';
    return 'Revisa el formato de ' + campo.nombre.toLowerCase() + '.';
  }
  puedeSalir() {
    return (
      !this.guardando() &&
      (!this.formulario.dirty || confirm('¿Descartar los cambios sin guardar?'))
    );
  }
  @HostListener('window:beforeunload', ['$event'])
  proteger(evento: BeforeUnloadEvent) {
    if (this.formulario.dirty) evento.preventDefault();
  }
  cerrar() {
    if (this.puedeSalir()) this.limpiar();
  }
  private limpiar() {
    this.formulario.markAsPristine();
    this.dialogo().nativeElement.close();
  }
  guardar() {
    this.error.set('');
    if (this.guardando()) return;
    for (const c of this.campos) {
      const control = this.formulario.get(c.clave)!;
      if (this.visible(c)) control.enable();
      else control.disable();
    }
    if (!validar(this.formulario)) return;
    if (this.seleccion && !confirm('¿Confirmar la operación «' + this.accion + '»?')) return;
    const valores: Record<string, string> = { accion: this.accion };
    for (const [clave, valor] of Object.entries(this.formulario.value))
      valores[clave] = String(valor ?? '').trim();
    this.guardando.set(true);
    this.api
      .guardar(this.recurso, valores, this.seleccion?.id)
      .pipe(finalize(() => this.guardando.set(false)))
      .subscribe({
        next: () => {
          this.limpiar();
          this.aviso.set('Cambios guardados.');
          this.cargar();
        },
        error: (e) => this.error.set(explicar(e)),
      });
  }
}
