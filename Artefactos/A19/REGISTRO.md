# A19. Gestión de pacientes: registro de trabajo

Responsable: Niurca Bone. Plazo en el cronograma: 02 al 05/01/2027. Issue #19.

## 02/01/2027

**Punto de partida**
- La pantalla existía, pero con datos simulados (`pacientes.ts`, `recursos.ts` y `simulador.ts`). No había API de pacientes.
- Las tablas `paciente` y `contacto_alternativo` ya estaban en V1 (A9 y A14). No hizo falta ninguna migración.

**Hecho**
- API de pacientes según el SD-02 del A12: buscar, registrar y actualizar el contacto.
- Pantalla «Pacientes» con el diseño del A13, conectada a la API. Se retiró la simulación de pacientes; agenda, alertas, excepciones, reportes y enlaces siguen simulados.

| Ruta | Rol |
|---|---|
| GET `/api/v1/pacientes?q=` | Recepcionista; Médico, sin nacimiento, dirección, teléfono ni contacto alternativo |
| POST `/api/v1/pacientes` | Recepcionista |
| PUT `/api/v1/pacientes/{id}/contacto` | Recepcionista |

**Recorrido por las tres capas**

| Capa | Archivos |
|---|---|
| Presentación | `features/pacientes`: `pacientes.ts`, `pacientes.html`, `formulario-paciente.ts` y `api-pacientes.ts` |
| Negocio | `PacienteController` y `PacienteService` |
| Datos | `Paciente`, `ContactoAlternativo` y `PacienteRepository` |

**Reglas**
- La búsqueda exige un criterio. El número debe ser exacto; el apellido puede ir incompleto. Devuelve como máximo 50.
- Una cédula tiene diez dígitos. El número se guarda en mayúsculas para que `ab1` y `AB1` no sean dos pacientes.
- Después del registro solo cambian dirección, teléfono, correo y contacto alternativo (RF-06).
- El contacto alternativo necesita nombre, teléfono y autorización. Si no se envía, el registrado no cambia.
- La fecha de autorización se renueva solo cuando cambia el contacto.

**Pruebas**

| Requisito | Qué se probó | Resultado |
|---|---|---|
| RF-04 (a) | Registro correcto; sin correo aparece «Contacto pendiente» | Pasa |
| RF-04 (b) | Mismo tipo y número: 409, también con dos registros a la vez | Pasa |
| RF-05 | Búsqueda por identificación y por apellido; `%` y `_` no funcionan como comodines | Pasa |
| RF-05 | El médico no recibe datos de más | Pasa |
| RF-06 (a) | Se actualiza el contacto y la identidad no cambia | Pasa |
| RF-06 (b), CP-F-06 | Registro con y sin contacto alternativo | Pasa |
| RN-11 | Contacto incompleto o sin autorización: 400 y no se guarda nada | Pasa |
| RF-02 | Administrador: 403 en todo. Médico: 403 al registrar y actualizar. Sin sesión: 401 | Pasa |
| ED-15 | Formatos, longitudes, fechas y campos obligatorios no válidos: 400 | Pasa |
| Persistencia | El paciente sigue después de reiniciar la API y PostgreSQL | Pasa |

- API: 140 pruebas, 43 de ellas nuevas ([salida](pruebas_API_2027-01-02.txt)). Checkstyle sin observaciones.
- Web: 40 pruebas, 8 de ellas nuevas, y 31 comprobaciones de `verificar` ([salida](pruebas_web_2027-01-02.txt)). Formato, ESLint y compilación sin errores.
- Navegador: recorrido completo en Chromium con PostgreSQL 18.7, Nginx, los datos ficticios del A14 y el usuario de base de datos limitado. La edición se revisó también a 360 px de ancho.
- Teclado: búsqueda, registro y edición completos con Tab, Espacio, Enter y Escape, con foco visible. Un detalle por mejorar: al registrar desde una búsqueda sin resultados, el foco vuelve al inicio de la página.

Capturas: [búsqueda de recepción](01_recepcion_busqueda.png), [validaciones del registro](02_registro_validaciones.png) y [búsqueda del médico](03_medico_busqueda.png).

**Problemas encontrados y corregidos**
- Al abrir el formulario por segunda vez se podía perder lo primero que se escribía. Lo detectó la prueba en el navegador.
- Nginx guardaba en su registro la dirección completa, con la cédula buscada. Ahora guarda la ruta sin parámetros.
- Ante un duplicado simultáneo, la API escribía la cédula en su registro. Se desactivó ese detalle en `application.yml`.

**Diferencias con otros artefactos**
- A12: las rutas usan `/api/v1` y los datos no válidos responden 400, no 422, como en A17, A18 y A20.
- A13: la lista no se carga al entrar, porque el SD-02 exige un criterio de búsqueda. El botón «Agendar» corresponde al A21.
- ED-07 pide tablas en plural y el prefijo `pk_`. El A9 aprobado usa nombres en singular y no nombra las claves primarias. No se cambió, porque afecta a todos los módulos.

**Decisiones por confirmar con el grupo**
- Qué datos ve el médico en la búsqueda. Se dejó lo que muestra el A13: identificación, nombre y correo.
- No se comprueba el dígito verificador de la cédula: el SRS no lo pide y los datos de prueba no lo cumplen.
- La fecha de nacimiento no puede ser anterior a 1900.
- No se puede quitar un contacto alternativo ni retirar su autorización. El SRS solo habla de registrar o actualizar (política pendiente en AO-07).

**Limitaciones**
- Corregir un nombre o una identificación mal escritos no está en el SRS y no está hecho.

**Pendiente**
- Revisión por otro integrante (ED-22) y revisión técnica formal.
- HTTPS (RNF-03), con el despliegue del A31.
- Medir RNF-01 con 20 usuarios a la vez.

## Correcciones tras la revisión del código (02/01/2027)

**Hecho**
- La búsqueda ya no distingue tildes ni la ñ: «Cedeno» encuentra «Cedeño».
- `V5__tipo_identificacion.sql`: la base solo acepta Cedula, Pasaporte u Otro (ED-08). V1 a V4 no cambian. **El número V5 queda ocupado.**
- Agenda, Alertas, Excepciones y Reportes se muestran en construcción, porque todavía no tienen API. En desarrollo se sigue viendo su simulación.
- Pantalla del enlace: quien ya confirmó todavía puede rechazar (A12, SD-06).
- La simulación usa los estados del A9 (Resuelta, Autorizada, Denegada) y el sobrecupo pide el tipo de consulta.
- Una sola función para los mensajes de error, `mensaje()`. No muestra los textos en inglés de Spring.
- El panel compartido ya no depende de las pantallas, y dos colores pasan a ser tokens (ED-11).

**Pruebas**
- API: 146, 6 de ellas nuevas. Web: 44, 4 de ellas nuevas, y 32 comprobaciones de `verificar`. Checkstyle, formato, ESLint y compilación sin errores.
- V5 se aplicó también sobre una base con los datos ficticios del A14.
- Navegador: las pantallas en construcción y la del enlace, con la compilación final y respuestas simuladas de la API.

**No se hizo**
- Exigir en la base que el contacto alternativo esté autorizado (RN-11). Los datos ficticios del A14 incluyen uno sin autorización, y el grupo todavía debe decidir cómo se retira.
- Cambiar los nombres de las tablas (ED-07): afecta al código de todos.
