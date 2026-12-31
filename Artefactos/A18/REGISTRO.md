# A18. Gestión de usuarios: registro de trabajo

Responsable: Alejandro Pallo. Plazo en el cronograma: 02 al 04/01/2027.

## 31/12/2026

**Hecho**
- API de cuentas según el SD-15 del A12: listar, registrar y cambiar rol o estado.
- Pantalla «Médicos y cuentas» del A13, parte de cuentas del personal. La parte de médicos es del A20.

**Permisos por rol** (tabla 5 del SRS). La base no guarda permisos por persona: dependen del rol.

| Rol | Puede |
|---|---|
| Administrador | Cuentas, roles, médicos, horarios, bloqueos, sobrecupos y reportes |
| Recepcionista | Pacientes, citas, agendas y alertas |
| Médico | Solo sus propias citas y su agenda |

**Sesiones y token**
- Un token vale solo para la sesión en la que se creó. Al salir, vencer o ser revocado, deja de servir.
- Cambiar el rol o el estado de una cuenta corta todas sus sesiones abiertas. Reactivarla no las recupera: hay que volver a entrar.

**Pruebas**

| Requisito | Qué se probó | Resultado |
|---|---|---|
| RF-03 (a) | Una cuenta activa nueva entra; una creada inactiva no | Pasa |
| RF-03 (b) | Al cambiar el rol se cortan sus sesiones y rigen los permisos nuevos | Pasa |
| RF-03 (c) | Una cuenta desactivada no entra ni continúa, y no se borra | Pasa |
| RF-02 (b) | Recepcionista y médico reciben 403 al ver, crear o cambiar cuentas | Pasa |
| SD-15 | Usuario repetido: 409. La respuesta nunca trae la contraseña | Pasa |

30 pruebas de la API con las del A17 ([salida](pruebas_API_2026-12-31.txt)) y 8 de la web.

**Problema encontrado y corregido**
- Al cambiar solo el estado de una cuenta, la respuesta fallaba porque el rol no estaba cargado. Lo detectaron las pruebas.

**Decisiones por confirmar con el grupo**
- La contraseña tiene mínimo 8 caracteres y el usuario entre 3 y 50. El SRS no fija estos valores.
- El administrador no puede cambiar su propia cuenta, para que el sistema no se quede sin administrador.
- El formulario pide «Usuario»; el prototipo dice «Nombre completo», pero la tabla `usuario` no tiene ese dato.

**Pendiente**
- Cambiar una contraseña olvidada: el SRS no lo pide y no está hecho.
- Unir la cuenta de un médico con su ficha, en el A20.
- Que un médico no vea citas ajenas (RF-02 a), cuando exista la agenda.
- Revisión técnica formal.

**Ajuste a los Estándares de desarrollo v2.1 (31/12/2026)**
- Colores, tipografía Inter y bordes comunes (ED-11, ED-12).
- Error debajo de cada campo y mensajes de éxito y error con color y texto (ED-13).
- Registro de cada cambio de cuenta (ED-20).
- Mismas carpetas y rutas `/api/v1/` que el A17.

**Mejora de las pantallas (31/12/2026)**
- Menú con íconos, inicio con los módulos de cada rol y diseño para celular, siguiendo el prototipo del A13.
- Cuentas: resumen, buscador y filtro por rol.
- Inicio de sesión: botón para ver la contraseña.
- Accesibilidad: 0 fallos con axe-core (WCAG 2.2 A y AA) en computadora y celular. La revisión automática no cubre todos los criterios.
- La web tiene ahora 14 pruebas.
