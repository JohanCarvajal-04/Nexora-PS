import { registerHooks } from 'node:module';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import assert from 'node:assert/strict';
import '@angular/compiler';
import { HttpRequest } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import ts from 'typescript';
// Carga módulos locales en memoria, sin generar artefactos dentro de src.
registerHooks({
  resolve(nombre, contexto, siguiente) {
    if (nombre.startsWith('.') && contexto.parentURL?.includes('/src/') && !nombre.endsWith('.ts'))
      nombre += '.ts';
    return siguiente(nombre, contexto);
  },
  load(url, contexto, siguiente) {
    if (!url.endsWith('.ts')) return siguiente(url, contexto);
    const source = ts.transpileModule(readFileSync(new URL(url), 'utf8'), {
      compilerOptions: {
        module: ts.ModuleKind.ESNext,
        target: ts.ScriptTarget.ES2022,
        experimentalDecorators: true,
      },
    }).outputText;
    return { format: 'module', source, shortCircuit: true };
  },
});
const { construir, validar } = await import('../src/app/shared/components/panel/formulario.ts');
const { crearFormulario } = await import('../src/app/features/pacientes/formulario-paciente.ts');
const { VISTAS } = await import('../src/app/features/vistas.ts');
const { simular } = await import('../src/app/core/simulador.ts');
const MENU = readFileSync(new URL('../src/app/core/menu.ts', import.meta.url), 'utf8');
const { ESTADOS } = await import('../src/app/core/recursos.ts');
const { INTERCEPTORES } = await import('../src/entornos/entorno.ts');
const BASE = {
  nombres: 'Prueba',
  apellidos: 'Ejemplo',
  direccion: 'Ejemplo',
  telefono: '0000000000',
  numeroIdentificacion: '0000000000',
  fechaNacimiento: '2000-01-01',
};
function esValido(datos) {
  const formulario = crearFormulario(null);
  formulario.patchValue({ ...BASE, ...datos });
  return formulario.valid;
}
async function pedir(ruta, datos) {
  const respuesta = await firstValueFrom(
    simular(new HttpRequest('POST', '/api/v1/' + ruta, datos), () => assert.fail()),
  );
  return respuesta.body;
}
test('Paciente sin correo', () => assert.ok(esValido({})));
for (const [clave, valor] of Object.entries({
  correo: 'abc',
  telefono: '123',
  contactoNombre: 'Ana',
  fechaNacimiento: '2999-01-01',
  numeroIdentificacion: '10',
  apellidos: ' ',
})) {
  test('Rechaza ' + clave, () => assert.equal(esValido({ [clave]: valor }), false));
}
test('Acepta contacto autorizado', () =>
  assert.ok(
    esValido({
      contactoNombre: 'Ana',
      contactoTelefono: '0000000000',
      contactoAutorizado: true,
    }),
  ));
test('Producción sin simulador', () => assert.equal(INTERCEPTORES.length, 0));
test('Menú administrativo', () =>
  assert.match(MENU, /ruta: 'cuentas'[^}]+roles: \['Administrador'\]/));
test('Los cinco estados coinciden con A9', () =>
  assert.deepEqual(ESTADOS, ['Programada', 'Confirmada', 'Cancelada', 'Atendida', 'No asistio']));
for (const codigo of ['revocado', 'vencido', 'utilizado', 'invalido']) {
  test('Enlace ' + codigo, async () =>
    assert.equal((await pedir('enlaces/consultas', { codigo })).estado, codigo),
  );
}
test('Quien confirmó todavía puede rechazar, y luego no hay más respuestas', async () => {
  const codigo = 'valido';
  const responder = async (decision) =>
    (await pedir('enlaces/respuestas', { codigo, decision })).estado;
  assert.equal((await pedir('enlaces/consultas', { codigo })).estado, 'valido');
  assert.equal(await responder('confirmar'), 'Confirmada');
  assert.equal((await pedir('enlaces/consultas', { codigo })).estado, 'Confirmada');
  assert.equal(await responder('rechazar'), 'Cancelada');
  assert.equal(await responder('confirmar'), 'Cancelada');
});
test('Solo se anuncian como listas las pantallas con API', () => {
  const listas = [...MENU.matchAll(/lista: true,\s+ruta: '(\w+)'/g)].map((m) => m[1]);
  assert.deepEqual(listas.sort(), ['bloqueos', 'cuentas', 'horarios', 'medicos', 'pacientes']);
});
function luminancia(hex) {
  const rgb = hex
    .match(/../g)
    .map((x) => parseInt(x, 16) / 255)
    .map((x) => (x <= 0.04045 ? x / 12.92 : ((x + 0.055) / 1.055) ** 2.4));
  return rgb[0] * 0.2126 + rgb[1] * 0.7152 + rgb[2] * 0.0722;
}
for (const [texto, fondo] of [
  ['0369A1', 'FFFFFF'],
  ['0F172A', 'F0F9FF'],
  ['065F46', 'ECFDF5'],
  ['991B1B', 'FEF2F2'],
  ['92400E', 'FFFBEB'],
]) {
  test('Contraste ' + texto, () =>
    assert.ok((luminancia(fondo) + 0.05) / (luminancia(texto) + 0.05) >= 4.5),
  );
}

for (const ruta of [
  'auth/login',
  'auth/sesion',
  'usuarios',
  'usuarios/roles',
  'medicos',
  'especialidades',
  'bloqueos',
  'pacientes',
  'pacientes/1/contacto',
]) {
  test('No intercepta solicitudes reales a ' + ruta, () => {
    const respuesta = simular(new HttpRequest('GET', '/api/v1/' + ruta), () => 'real');
    assert.equal(respuesta, 'real');
  });
}
test('Intervalo invertido', () => {
  const grupo = construir(VISTAS.agenda.acciones.Reprogramar, {
    fecha: '2030-10-11',
    inicio: '15:00',
    fin: '14:00',
  });
  assert.equal(validar(grupo), false);
});
