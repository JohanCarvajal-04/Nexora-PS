import { Vista } from '../../core/recursos';
export const PACIENTES: Vista = {
  alta: 'Nuevo paciente',
  campos: [
    {
      clave: 'tipoIdentificacion',
      nombre: 'Tipo de identificación',
      opciones: ['Cédula', 'Pasaporte', 'Otro'],
    },
    {
      clave: 'numeroIdentificacion',
      nombre: 'Número de identificación',
      tipo: 'text',
      max: 20,
    },
    {
      clave: 'nombres',
      nombre: 'Nombres',
    },
    {
      clave: 'apellidos',
      nombre: 'Apellidos',
    },
    {
      clave: 'nacimiento',
      nombre: 'Fecha de nacimiento',
      tipo: 'date',
    },
    {
      clave: 'direccion',
      nombre: 'Dirección',
      tipo: 'text',
      max: 200,
    },
    {
      clave: 'telefono',
      nombre: 'Teléfono',
      tipo: 'tel',
      max: 20,
    },
    {
      clave: 'correo',
      nombre: 'Correo electrónico',
      tipo: 'email',
      max: 120,
      opcional: true,
    },
    {
      clave: 'alternativo',
      nombre: 'Nombre del contacto alternativo',
      tipo: 'text',
      max: 80,
      opcional: true,
    },
    {
      clave: 'telefonoAlternativo',
      nombre: 'Teléfono alternativo',
      tipo: 'tel',
      max: 20,
      opcional: true,
    },
    {
      clave: 'autorizado',
      nombre: 'Tengo autorización para usar este contacto',
      tipo: 'checkbox',
      max: 2,
      opcional: true,
    },
  ],
  acciones: {
    'Editar contacto': [
      {
        clave: 'direccion',
        nombre: 'Dirección',
        tipo: 'text',
        max: 200,
      },
      {
        clave: 'telefono',
        nombre: 'Teléfono',
        tipo: 'tel',
        max: 20,
      },
      {
        clave: 'correo',
        nombre: 'Correo electrónico',
        tipo: 'email',
        max: 120,
        opcional: true,
      },
      {
        clave: 'alternativo',
        nombre: 'Nombre del contacto alternativo',
        tipo: 'text',
        max: 80,
        opcional: true,
      },
      {
        clave: 'telefonoAlternativo',
        nombre: 'Teléfono alternativo',
        tipo: 'tel',
        max: 20,
        opcional: true,
      },
      {
        clave: 'autorizado',
        nombre: 'Tengo autorización para usar este contacto',
        tipo: 'checkbox',
        max: 2,
        opcional: true,
      },
    ],
  },
};
