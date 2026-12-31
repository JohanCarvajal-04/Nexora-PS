import { Vista } from '../../core/recursos';
export const MEDICOS: Vista = {
  alta: 'Nuevo médico',
  campos: [
    {
      clave: 'nombres',
      nombre: 'Nombres',
    },
    {
      clave: 'apellidos',
      nombre: 'Apellidos',
    },
    {
      clave: 'especialidad',
      nombre: 'Especialidad',
    },
    {
      clave: 'estado',
      nombre: 'Estado',
      opciones: ['Activo', 'Inactivo'],
    },
  ],
  acciones: {
    Editar: [
      {
        clave: 'nombres',
        nombre: 'Nombres',
      },
      {
        clave: 'apellidos',
        nombre: 'Apellidos',
      },
      {
        clave: 'especialidad',
        nombre: 'Especialidad',
      },
      {
        clave: 'estado',
        nombre: 'Estado',
        opciones: ['Activo', 'Inactivo'],
      },
    ],
  },
};
