import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API } from '../../entornos/entorno';
/** Contrato provisional para las vistas sin API publicada. */
export interface Registro {
  id: string;
  titulo: string;
  detalle: string;
  estado?: string;
  valores: Record<string, string>;
}
/** Descripción de un control de entrada y sus restricciones de presentación. */
export interface Campo {
  clave: string;
  nombre: string;
  tipo?: string;
  opciones?: string[];
  opcional?: boolean;
  max?: number;
}
/** Operaciones disponibles en una pantalla. */
export interface Vista {
  alta?: string;
  campos: Campo[];
  acciones?: Record<string, Campo[]>;
}
export const ESTADOS = ['Programada', 'Confirmada', 'Cancelada', 'Atendida', 'No asistio'] as const;
@Injectable({ providedIn: 'root' })
export class Recursos {
  private http = inject(HttpClient);
  listar(recurso: string) {
    return this.http.get<Registro[]>(API + recurso);
  }
  guardar(recurso: string, valores: Record<string, string>, id?: string) {
    return id
      ? this.http.patch<Registro>(API + recurso + '/' + encodeURIComponent(id), valores)
      : this.http.post<Registro>(API + recurso, valores);
  }
}
