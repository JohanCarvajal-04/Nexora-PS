import { Vista } from '../../core/recursos';
export const HORARIOS: Vista = {
  alta: 'Nueva franja',
  campos: [
    {
      clave: 'medico',
      nombre: 'Médico',
    },
    {
      clave: 'dia',
      nombre: 'Día',
      opciones: ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'],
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
      clave: 'primera',
      nombre: 'Minutos de primera consulta',
      tipo: 'number',
    },
    {
      clave: 'seguimiento',
      nombre: 'Minutos de seguimiento',
      tipo: 'number',
    },
  ],
  acciones: {
    Modificar: [
      {
        clave: 'dia',
        nombre: 'Día',
        opciones: ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'],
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
        clave: 'primera',
        nombre: 'Minutos de primera consulta',
        tipo: 'number',
      },
      {
        clave: 'seguimiento',
        nombre: 'Minutos de seguimiento',
        tipo: 'number',
      },
    ],
  },
};
