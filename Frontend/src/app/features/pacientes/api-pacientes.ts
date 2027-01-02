import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BASE } from '../../../entornos/base';

export type TipoIdentificacion = 'Cedula' | 'Pasaporte' | 'Otro';

export interface ContactoAlternativo {
  nombre: string;
  telefono: string;
  autorizado: boolean;
}

/** Datos que recepción puede cambiar después del registro (RF-06). */
export interface DatosContacto {
  direccion: string;
  telefono: string;
  correo: string | null;
  /** En null, la API conserva el contacto que ya estaba registrado. */
  contactoAlternativo: ContactoAlternativo | null;
}

export interface PacienteNuevo extends DatosContacto {
  tipoIdentificacion: TipoIdentificacion;
  numeroIdentificacion: string;
  nombres: string;
  apellidos: string;
  fechaNacimiento: string;
}

/** Al médico le llegan en null el nacimiento, la dirección, el teléfono y el contacto alternativo. */
export interface Paciente {
  id: number;
  tipoIdentificacion: TipoIdentificacion;
  numeroIdentificacion: string;
  nombres: string;
  apellidos: string;
  fechaNacimiento: string | null;
  direccion: string | null;
  telefono: string | null;
  correo: string | null;
  contactoPendiente: boolean;
  contactoAlternativo: ContactoAlternativo | null;
}

const API = BASE + 'pacientes';

/** Pacientes en la API (A12, SD-02). */
@Injectable({ providedIn: 'root' })
export class ApiPacientes {
  private readonly http = inject(HttpClient);

  buscar(criterio: string) {
    return this.http.get<Paciente[]>(API, { params: { q: criterio } });
  }

  registrar(paciente: PacienteNuevo) {
    return this.http.post<Paciente>(API, paciente);
  }

  actualizarContacto(id: number, datos: DatosContacto) {
    return this.http.put<Paciente>(`${API}/${id}/contacto`, datos);
  }
}
