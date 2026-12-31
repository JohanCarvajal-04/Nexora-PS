# A20. Gestión de médicos y horarios: registro de trabajo

Responsable: Johan Carvajal. Plazo en el cronograma: 02 al 06/01/2027.

## 31/12/2026. Primera parte: médicos y especialidades

**Hecho**
- Migración V4: tipos «Primera consulta» y «Seguimiento». No falla si ya existen.
- API de médicos y especialidades según el SD-13 del A12: listar, registrar, modificar y vincular la cuenta.
- Pantalla «Médicos». Reemplaza la de datos simulados.
- Scripts de `BD` ajustados, porque también insertaban los tipos de consulta.

| Ruta | Rol |
|---|---|
| GET `/api/v1/medicos?estado=` | Administrador; Recepcionista solo recibe los activos y sin su cuenta |
| POST `/api/v1/medicos`, PATCH `/api/v1/medicos/{id}` | Administrador |
| PUT `/api/v1/medicos/{id}/cuenta` | Administrador |
| GET y POST `/api/v1/especialidades` | Administrador |

**Pruebas**

| Requisito | Qué se probó | Resultado |
|---|---|---|
| RF-07 | Un médico activo aparece para recepción; uno inactivo no | Pasa |
| RF-07 | Desactivar no borra al médico | Pasa |
| RF-02 | Recepcionista y Médico reciben 403 al modificar; sin sesión, 401 | Pasa |
| SD-13 | Cuenta inactiva, de otro rol, ya usada o médico ya vinculado: 409 | Pasa |
| A14 | Integridad, permisos y concurrencia con V4 | Pasa |

46 pruebas de la API, 22 de la web y 29 comprobaciones de `npm run verificar`. También se revisó en el navegador, en computadora y celular, con el usuario de base de datos de permisos limitados.

**Diferencias con el A12**
- Las rutas usan `/api/v1` y los datos no válidos responden 400, como en el A17 y el A18.

**Decisiones por confirmar con el grupo**
- Se permiten dos médicos con el mismo nombre: la tabla no tiene cédula ni otro dato que los distinga.
- Una cuenta vinculada no se puede cambiar por otra (SD-13). La pantalla lo avisa antes de guardar.
- Qué hacer con las citas futuras al desactivar un médico. Por ahora no se avisa cuántas tiene.

## 31/12/2026. Segunda parte: franjas y duraciones

**Hecho**
- API de franjas y duraciones según el SD-13 del A12.
- Pantalla «Horarios»: semana de cada médico y duración por tipo de consulta. Reemplaza la de datos simulados.
- Las pantallas «Médicos» y «Horarios» se cargan al abrirlas, para no pasar el límite de tamaño de la página inicial.

| Ruta (solo Administrador) | Para qué |
|---|---|
| GET y POST `/api/v1/medicos/{id}/horarios` | Ver y agregar franjas |
| PATCH `/api/v1/medicos/{id}/horarios/{idHorario}` | Modificar, desactivar o reactivar |
| GET `/api/v1/medicos/{id}/duraciones` | Ver los minutos de cada tipo de consulta |
| PUT `/api/v1/medicos/{id}/duraciones/{idTipo}` | Definir los minutos |

**Pruebas**

| Requisito | Qué se probó | Resultado |
|---|---|---|
| RF-08 (a) | Franja válida se guarda; superpuesta da 409; contigua se acepta | Pasa |
| RF-08 (a) | Reactivar una franja que ahora se cruza con otra da 409 | Pasa |
| RF-08 (b) | Cada médico tiene su duración por tipo de consulta | Pasa |
| RF-08 | Día, horas o minutos no válidos: 400 | Pasa |
| RF-02 | Recepcionista y Médico reciben 403; sin sesión, 401 | Pasa |

65 pruebas de la API ([salida](pruebas_API_2026-12-31.txt)), 27 de la web y 29 comprobaciones de `npm run verificar`. También se revisó en el navegador, en computadora y celular.

**Decisiones por confirmar con el grupo**
- La duración va de 1 a 1440 minutos: una cita empieza y termina el mismo día. El SRS no fija un máximo.
- Una franja no puede terminar a medianoche; lo más tarde es 23:59.
- Al cambiar o desactivar una franja, las citas ya registradas no se tocan. La pantalla lo dice, pero todavía no cuenta cuántas quedan fuera.

**Pendiente**
- Bloqueos, disponibilidad, citas afectadas y `GET /api/v1/tipos-consulta`, que usará el A21.
- RF-08 (b): comprobar que 30 y 45 minutos dan intervalos distintos, junto con la disponibilidad.
- En el A18: impedir o avisar cuando se cambia el rol de una cuenta ya vinculada a un médico.
- Revisión técnica formal.
