import { Vista } from '../../core/recursos';
export const BLOQUEOS: Vista = {
  alta: 'Nuevo bloqueo',
  campos: [
    {
      clave: 'tipo',
      nombre: 'Tipo',
      opciones: ['Ausencia', 'Feriado', 'Cierre'],
    },
    {
      clave: 'medico',
      nombre: 'Médico',
    },
    {
      clave: 'desde',
      nombre: 'Desde',
      tipo: 'datetime-local',
    },
    {
      clave: 'hasta',
      nombre: 'Hasta',
      tipo: 'datetime-local',
    },
    {
      clave: 'motivo',
      nombre: 'Motivo administrativo',
      tipo: 'text',
      max: 200,
    },
  ],
  acciones: {},
};
