import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import {
  LucideInfo,
  LucidePencil,
  LucidePlus,
  LucideSearch,
  LucideUsers,
  LucideX,
} from '@lucide/angular';
import { Observable, finalize } from 'rxjs';
import { explicar, mensaje } from '../../core/errores';
import { Sesion } from '../../core/sesion';
import { Avatar } from '../../shared/components/avatar';
import { Aviso } from '../../shared/components/aviso';
import { fechaLocal } from '../../shared/components/panel/formulario';
import { ApiPacientes, Paciente, TipoIdentificacion } from './api-pacientes';
import {
  CampoPaciente,
  crearFormulario,
  datosContacto,
  errorDe,
  pacienteNuevo,
} from './formulario-paciente';

interface Entrada {
  clave: Exclude<CampoPaciente, 'tipoIdentificacion' | 'contactoAutorizado'>;
  nombre: string;
  tipo?: string;
  maximo?: number;
}

const IDENTIDAD: Entrada[] = [
  { clave: 'numeroIdentificacion', nombre: 'Número de identificación', maximo: 20 },
  { clave: 'nombres', nombre: 'Nombres', maximo: 80 },
  { clave: 'apellidos', nombre: 'Apellidos', maximo: 80 },
  { clave: 'fechaNacimiento', nombre: 'Fecha de nacimiento', tipo: 'date' },
];
const CONTACTO: Entrada[] = [
  { clave: 'direccion', nombre: 'Dirección', maximo: 200 },
  { clave: 'telefono', nombre: 'Teléfono', tipo: 'tel', maximo: 20 },
  { clave: 'correo', nombre: 'Correo electrónico (opcional)', tipo: 'email', maximo: 120 },
];
const ALTERNATIVO: Entrada[] = [
  { clave: 'contactoNombre', nombre: 'Nombre del contacto', maximo: 80 },
  { clave: 'contactoTelefono', nombre: 'Teléfono del contacto', tipo: 'tel', maximo: 20 },
];

/** La API devuelve como máximo esta cantidad. */
const MAXIMO = 50;

/** Registro, búsqueda y contacto de los pacientes (RF-04 a RF-06; A12, SD-02). */
@Component({
  selector: 'app-pacientes',
  imports: [
    Avatar,
    Aviso,
    LucideInfo,
    LucidePencil,
    LucidePlus,
    LucideSearch,
    LucideUsers,
    LucideX,
    NgTemplateOutlet,
    ReactiveFormsModule,
  ],
  templateUrl: './pacientes.html',
})
export class Pacientes {
  private readonly api = inject(ApiPacientes);
  private readonly cambios = inject(ChangeDetectorRef);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly esRecepcion = inject(Sesion).rol() === 'Recepcionista';
  readonly tipos: Record<TipoIdentificacion, string> = {
    Cedula: 'Cédula',
    Pasaporte: 'Pasaporte',
    Otro: 'Otro',
  };
  readonly opciones = Object.keys(this.tipos) as TipoIdentificacion[];
  readonly hoy = fechaLocal();
  readonly maximo = MAXIMO;
  readonly alternativo = ALTERNATIVO;

  readonly criterio = new FormControl('', { nonNullable: true });
  /** En null, todavía no se ha buscado. */
  readonly pacientes = signal<Paciente[] | null>(null);
  readonly buscando = signal(false);
  readonly errorBusqueda = signal('');
  readonly fallo = signal('');
  readonly aviso = signal('');
  readonly elegido = signal<Paciente | null>(null);
  readonly revisado = signal(false);
  readonly guardando = signal(false);
  readonly error = signal('');
  formulario = crearFormulario(null);

  buscar() {
    if (this.buscando()) return;
    const texto = this.criterio.value.trim();
    this.aviso.set('');
    this.fallo.set('');
    this.errorBusqueda.set(texto ? '' : 'Escribe una identificación o un apellido.');
    if (!texto) return;
    this.buscando.set(true);
    this.pacientes.set(null);
    this.api
      .buscar(texto)
      .pipe(finalize(() => this.buscando.set(false)))
      .subscribe({
        next: (p) => this.pacientes.set(p),
        error: (e) => this.fallo.set(motivo(e)),
      });
  }

  abrir(paciente: Paciente | null) {
    this.elegido.set(paciente);
    this.formulario = crearFormulario(paciente);
    this.revisado.set(false);
    this.error.set('');
    this.aviso.set('');
    // El formulario es nuevo: se enlaza antes de mostrarlo para no perder lo primero que se escriba.
    this.cambios.detectChanges();
    this.dialogo().nativeElement.showModal();
  }

  /** Al corregir el contacto, la identidad se muestra como texto. */
  entradas() {
    return this.elegido() ? CONTACTO : [...IDENTIDAD, ...CONTACTO];
  }

  errorDe(campo: CampoPaciente) {
    return this.revisado() ? errorDe(this.formulario, campo) : '';
  }

  puedeSalir() {
    return (
      !this.guardando() &&
      (!this.formulario.dirty || confirm('¿Descartar los cambios del paciente?'))
    );
  }

  descartar() {
    if (this.puedeSalir()) this.cerrar();
  }

  guardar() {
    if (this.guardando()) return;
    this.revisado.set(true);
    if (this.formulario.invalid) return;
    const paciente = this.elegido();
    if (paciente) {
      this.enviar(
        this.api.actualizarContacto(paciente.id, datosContacto(this.formulario, paciente)),
        (p) => {
          this.aviso.set(`Se actualizó el contacto de ${this.nombre(p)}.`);
          this.pacientes.update((lista) => lista!.map((x) => (x.id === p.id ? p : x)));
        },
      );
    } else {
      this.enviar(this.api.registrar(pacienteNuevo(this.formulario)), (p) => {
        this.aviso.set(
          `Se registró a ${this.nombre(p)}.` + (p.contactoPendiente ? ' Falta su correo.' : ''),
        );
        this.fallo.set('');
        this.errorBusqueda.set('');
        this.criterio.setValue(p.numeroIdentificacion);
        this.pacientes.set([p]);
      });
    }
  }

  nombre(p: Paciente) {
    return `${p.nombres} ${p.apellidos}`;
  }

  private enviar(peticion: Observable<Paciente>, exito: (p: Paciente) => void) {
    this.error.set('');
    this.guardando.set(true);
    peticion.pipe(finalize(() => this.guardando.set(false))).subscribe({
      next: (p) => {
        this.cerrar();
        exito(p);
      },
      error: (e) => this.error.set(motivo(e)),
    });
  }

  private cerrar() {
    this.formulario.markAsPristine();
    this.dialogo().nativeElement.close();
  }
}

/** Spring responde en inglés cuando falla la validación de un campo. */
function motivo(e: HttpErrorResponse) {
  return e.status === 400 ? explicar(e) : mensaje(e);
}
