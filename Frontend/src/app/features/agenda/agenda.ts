import { Vista } from '../../core/recursos';
export const AGENDA: Vista = {
  alta: 'Nueva cita',
  campos: [
    {
      clave: 'paciente',
      nombre: 'Paciente · identificación',
    },
    {
      clave: 'medico',
      nombre: 'Médico',
    },
    {
      clave: 'fecha',
      nombre: 'Fecha',
      tipo: 'date',
    },
    {
      clave: 'inicio',
      nombre: 'Desde',
      tipo: 'time',
    },
    {
      clave: 'fin',
      nombre: 'Hasta',
      tipo: 'time',
    },
    {
      clave: 'consulta',
      nombre: 'Consulta',
      opciones: ['Primera consulta', 'Seguimiento'],
    },
    {
      clave: 'motivo',
      nombre: 'Motivo administrativo',
      tipo: 'text',
      max: 200,
    },
    {
      clave: 'preferente',
      nombre: 'Fecha preferente',
      tipo: 'date',
      max: 20,
      opcional: true,
    },
  ],
  acciones: {
    Reprogramar: [
      {
        clave: 'fecha',
        nombre: 'Fecha',
        tipo: 'date',
      },
      {
        clave: 'inicio',
        nombre: 'Desde',
        tipo: 'time',
      },
      {
        clave: 'fin',
        nombre: 'Hasta',
        tipo: 'time',
      },
    ],
    Cancelar: [
      {
        clave: 'motivo',
        nombre: 'Motivo administrativo',
        tipo: 'text',
        max: 200,
      },
    ],
    'Registrar asistencia': [
      {
        clave: 'asistencia',
        nombre: 'Resultado',
        opciones: ['Atendida', 'No asistio'],
      },
    ],
  },
};
