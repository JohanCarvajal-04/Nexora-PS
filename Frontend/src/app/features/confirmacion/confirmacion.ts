import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { finalize } from 'rxjs';
import { API, SIMULADO } from '../../../entornos/entorno';
import { LogoNexora } from '../../shared/components/logo-nexora/logo-nexora';
interface Respuesta {
  estado: string;
  detalle?: string;
}
@Component({
  selector: 'app-confirmacion',
  imports: [LogoNexora],
  templateUrl: './confirmacion.html',
})
export class Confirmacion {
  private http = inject(HttpClient);
  private codigo = inject(ActivatedRoute).snapshot.fragment;
  readonly simulado = SIMULADO;
  readonly cargando = signal(false);
  readonly resultado = signal<Respuesta>({ estado: 'invalido' });
  readonly mensajes: Partial<Record<string, string>> = {
    utilizado: 'Ya se registró una respuesta.',
    invalido: 'El enlace no es válido.',
    vencido: 'El enlace venció.',
    revocado: 'El enlace fue revocado.',
    Confirmada: 'Asistencia confirmada.',
    Cancelada: 'Cita cancelada por rechazo.',
    error: 'No pudimos consultar tu cita.',
  };
  constructor() {
    this.enviar();
  }
  enviar(decision?: 'confirmar' | 'rechazar') {
    if (!this.codigo || this.cargando()) return;
    const { estado } = this.resultado();
    // Quien ya confirmó todavía puede rechazar antes de la cita (A12, SD-06).
    const puede = estado === 'valido' || (estado === 'Confirmada' && decision === 'rechazar');
    if (decision && !puede) return;
    if (decision === 'rechazar' && !confirm('¿Rechazar la asistencia y cancelar la cita?')) return;
    this.cargando.set(true);
    this.http
      .post<Respuesta>(API + 'enlaces/' + (decision ? 'respuestas' : 'consultas'), {
        codigo: this.codigo,
        decision,
      })
      .pipe(finalize(() => this.cargando.set(false)))
      .subscribe({
        next: (r) => this.resultado.set(r),
        error: () => this.resultado.set({ estado: 'error' }),
      });
  }
}
