import { FormControl, FormRecord, Validators } from '@angular/forms';
import { Campo } from '../../../core/recursos';
export function construir(campos: Campo[], valores: Record<string, string>) {
  const grupo = new FormRecord<FormControl<string>>({});
  for (const campo of campos) {
    const reglas = [Validators.maxLength(campo.max ?? 80)];
    if (!campo.opcional) reglas.push(Validators.required, Validators.pattern(/\S/));
    if (campo.tipo === 'tel') reglas.push(Validators.pattern(/^\+?[0-9]{7,19}$/));
    if (campo.tipo === 'email')
      reglas.push(Validators.email, Validators.pattern(/^[^@\s]+@[^@\s]+\.[^@\s]+$/));
    if (campo.tipo === 'number') reglas.push(Validators.min(1), Validators.pattern(/^\d+$/));
    if (campo.clave === 'numeroIdentificacion') reglas.push(Validators.pattern(/^[a-zA-Z0-9-]+$/));
    grupo.addControl(
      campo.clave,
      new FormControl(valores[campo.clave] ?? '', { nonNullable: true, validators: reglas }),
    );
  }
  return grupo;
}
export function validar(grupo: ReturnType<typeof construir>) {
  grupo.markAllAsTouched();
  for (const control of Object.values(grupo.controls)) {
    control.updateValueAndValidity();
  }
  const v = grupo.getRawValue();
  function error(clave: string, texto: string) {
    grupo.get(clave)?.setErrors({ aviso: texto });
  }
  if (v['alternativo'] || v['telefonoAlternativo'] || v['autorizado'] === 'si') {
    if (!v['alternativo']?.trim()) error('alternativo', 'Escribe el nombre del contacto.');
    if (!v['telefonoAlternativo'])
      error('telefonoAlternativo', 'Escribe el teléfono del contacto.');
    if (v['autorizado'] !== 'si') error('autorizado', 'Confirma la autorización del paciente.');
  }
  if (v['tipoIdentificacion'] === 'Cédula' && !/^\d{10}$/.test(v['numeroIdentificacion']))
    error('numeroIdentificacion', 'Escribe los diez dígitos de la cédula.');
  if (v['nacimiento'] > fechaLocal()) error('nacimiento', 'Elige una fecha que no sea futura.');
  for (const [inicio, fin] of [
    ['inicio', 'fin'],
    ['desde', 'hasta'],
  ]) {
    if (v[inicio] && v[fin] && v[inicio] >= v[fin])
      error(fin, 'La hora final debe ser posterior al inicio.');
  }
  return grupo.valid;
}
export function fechaLocal(fecha = new Date()) {
  return new Date(fecha.getTime() - fecha.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}
