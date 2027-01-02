import { Vista } from '../../core/recursos';
export const EXCEPCIONES: Vista = {
  alta: 'Solicitar sobrecupo',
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
      clave: 'justificacion',
      nombre: 'Justificación',
      tipo: 'text',
      max: 500,
    },
  ],
  acciones: {
    Resolver: [
      {
        clave: 'respuesta',
        nombre: 'Decisión',
        opciones: ['Autorizada', 'Denegada'],
      },
      {
        clave: 'motivo',
        nombre: 'Motivo administrativo',
        tipo: 'text',
        max: 200,
      },
    ],
  },
};
