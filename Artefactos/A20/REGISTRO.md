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

46 pruebas de la API ([salida](pruebas_API_2026-12-31.txt)), 22 de la web y 29 comprobaciones de `npm run verificar`. También se revisó en el navegador, en computadora y celular, con el usuario de base de datos de permisos limitados.

**Diferencias con el A12**
- Las rutas usan `/api/v1` y los datos no válidos responden 400, como en el A17 y el A18.

**Decisiones por confirmar con el grupo**
- Se permiten dos médicos con el mismo nombre: la tabla no tiene cédula ni otro dato que los distinga.
- Una cuenta vinculada no se puede cambiar por otra (SD-13). La pantalla lo avisa antes de guardar.
- Qué hacer con las citas futuras al desactivar un médico. Por ahora no se avisa cuántas tiene.

**Pendiente**
- Franjas, duraciones, bloqueos, disponibilidad y citas afectadas.
- En el A18: impedir o avisar cuando se cambia el rol de una cuenta ya vinculada a un médico.
- Revisión técnica formal.
