import {
  AbstractControl,
  FormControl,
  FormGroup,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { fechaLocal } from '../../shared/components/panel/formulario';
import { DatosContacto, Paciente, PacienteNuevo, TipoIdentificacion } from './api-pacientes';

/** Las mismas reglas que comprueba la API; las longitudes son las de la base (A9). */
const TELEFONO = Validators.pattern(/^\+?[0-9]{7,19}$/);
const CORREO = Validators.pattern(/^[^@\s]+@[^@\s]+\.[^@\s]+$/);
const NACIMIENTO_MINIMO = '1900-01-01';

function texto(valor: string, maximo: number) {
  return new FormControl(valor, {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(maximo)],
  });
}

/** Con un paciente, la identidad queda bloqueada: solo se corrige el contacto (RF-06). */
export function crearFormulario(paciente: Paciente | null) {
  const alternativo = paciente?.contactoAlternativo;
  const grupo = new FormGroup(
    {
      tipoIdentificacion: new FormControl<TipoIdentificacion>(
        paciente?.tipoIdentificacion ?? 'Cedula',
        { nonNullable: true },
      ),
      numeroIdentificacion: new FormControl(paciente?.numeroIdentificacion ?? '', {
        nonNullable: true,
        validators: [Validators.required, Validators.pattern(/^\s*[a-zA-Z0-9-]{1,20}\s*$/)],
      }),
      nombres: texto(paciente?.nombres ?? '', 80),
      apellidos: texto(paciente?.apellidos ?? '', 80),
      fechaNacimiento: new FormControl(paciente?.fechaNacimiento ?? '', {
        nonNullable: true,
        validators: Validators.required,
      }),
      direccion: texto(paciente?.direccion ?? '', 200),
      telefono: new FormControl(paciente?.telefono ?? '', {
        nonNullable: true,
        validators: [Validators.required, TELEFONO],
      }),
      correo: new FormControl(paciente?.correo ?? '', {
        nonNullable: true,
        validators: [Validators.email, CORREO, Validators.maxLength(120)],
      }),
      contactoNombre: new FormControl(alternativo?.nombre ?? '', {
        nonNullable: true,
        validators: Validators.maxLength(80),
      }),
      contactoTelefono: new FormControl(alternativo?.telefono ?? '', {
        nonNullable: true,
        validators: TELEFONO,
      }),
      contactoAutorizado: new FormControl(alternativo?.autorizado ?? false, { nonNullable: true }),
    },
    { validators: (g) => revisar(g as FormularioPaciente, paciente) },
  );
  if (paciente) {
    for (const clave of IDENTIDAD) grupo.controls[clave].disable();
    grupo.updateValueAndValidity();
  }
  return grupo;
}

const IDENTIDAD = [
  'tipoIdentificacion',
  'numeroIdentificacion',
  'nombres',
  'apellidos',
  'fechaNacimiento',
] as const;

export type FormularioPaciente = FormGroup<{
  tipoIdentificacion: FormControl<TipoIdentificacion>;
  numeroIdentificacion: FormControl<string>;
  nombres: FormControl<string>;
  apellidos: FormControl<string>;
  fechaNacimiento: FormControl<string>;
  direccion: FormControl<string>;
  telefono: FormControl<string>;
  correo: FormControl<string>;
  contactoNombre: FormControl<string>;
  contactoTelefono: FormControl<string>;
  contactoAutorizado: FormControl<boolean>;
}>;

export type CampoPaciente = keyof FormularioPaciente['controls'];

const MENSAJES: Record<CampoPaciente, string> = {
  tipoIdentificacion: 'Elige el tipo de identificación.',
  numeroIdentificacion: 'Usa hasta 20 letras, números o guiones.',
  nombres: 'Escribe los nombres.',
  apellidos: 'Escribe los apellidos.',
  fechaNacimiento: 'Elige la fecha de nacimiento.',
  direccion: 'Escribe la dirección.',
  telefono: 'Escribe de 7 a 19 dígitos, sin espacios.',
  correo: 'Usa el formato nombre@dominio.com.',
  contactoNombre: 'Escribe el nombre del contacto.',
  contactoTelefono: 'Escribe de 7 a 19 dígitos, sin espacios.',
  contactoAutorizado: 'Confirma la autorización del paciente.',
};

export function errorDe(formulario: FormularioPaciente, campo: CampoPaciente): string {
  const control: AbstractControl = formulario.controls[campo];
  return control.invalid ? MENSAJES[campo] : (formulario.errors?.[campo] ?? '');
}

/** Reglas que dependen de más de un campo. Devuelve el mensaje de cada campo con error. */
function revisar(
  formulario: FormularioPaciente,
  anterior: Paciente | null,
): ValidationErrors | null {
  const v = formulario.getRawValue();
  const errores: ValidationErrors = {};
  if (!anterior) {
    if (v.tipoIdentificacion === 'Cedula' && !/^\d{10}$/.test(v.numeroIdentificacion.trim()))
      errores['numeroIdentificacion'] = 'Escribe los diez dígitos de la cédula.';
    if (v.fechaNacimiento > fechaLocal())
      errores['fechaNacimiento'] = 'Elige una fecha que no sea futura.';
    else if (v.fechaNacimiento && v.fechaNacimiento < NACIMIENTO_MINIMO)
      errores['fechaNacimiento'] = 'Revisa el año de nacimiento.';
  }
  if (contactoCambiado(formulario, anterior)) {
    if (!v.contactoNombre.trim()) errores['contactoNombre'] = MENSAJES.contactoNombre;
    if (!v.contactoTelefono) errores['contactoTelefono'] = MENSAJES.contactoTelefono;
    if (!v.contactoAutorizado) errores['contactoAutorizado'] = MENSAJES.contactoAutorizado;
  }
  return Object.keys(errores).length ? errores : null;
}

/** Si el contacto sigue como estaba, no se envía: así conserva su fecha de autorización. */
function contactoCambiado(formulario: FormularioPaciente, anterior: Paciente | null) {
  const v = formulario.getRawValue();
  const previo = anterior?.contactoAlternativo;
  return (
    v.contactoNombre.trim() !== (previo?.nombre ?? '') ||
    v.contactoTelefono !== (previo?.telefono ?? '') ||
    v.contactoAutorizado !== (previo?.autorizado ?? false)
  );
}

export function datosContacto(
  formulario: FormularioPaciente,
  anterior: Paciente | null,
): DatosContacto {
  const v = formulario.getRawValue();
  return {
    direccion: v.direccion.trim(),
    telefono: v.telefono,
    correo: v.correo || null,
    contactoAlternativo: contactoCambiado(formulario, anterior)
      ? {
          nombre: v.contactoNombre.trim(),
          telefono: v.contactoTelefono,
          autorizado: v.contactoAutorizado,
        }
      : null,
  };
}

export function pacienteNuevo(formulario: FormularioPaciente): PacienteNuevo {
  const v = formulario.getRawValue();
  return {
    tipoIdentificacion: v.tipoIdentificacion,
    numeroIdentificacion: v.numeroIdentificacion.trim(),
    nombres: v.nombres.trim(),
    apellidos: v.apellidos.trim(),
    fechaNacimiento: v.fechaNacimiento,
    ...datosContacto(formulario, null),
  };
}
