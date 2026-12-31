# A17. Inicio de sesión y roles con JWT: registro de trabajo

Responsable: Alejandro Pallo. Plazo en el cronograma: 29/12/2026 al 01/01/2027.

## 31/12/2026

**Hecho**
- API en Spring Boot 4.1 y Java 25 con tres capas: entrar, consultar la sesión y salir (SD-01 del A12).
- Página web en Angular 22 y Tailwind: inicio de sesión y menú según el rol (A13).
- Migración `V2__roles.sql` con Administrador, Recepcionista y Médico.
- La API y la web se encienden con el mismo `docker compose` del A16.

**Pruebas**

| Requisito | Qué se probó | Resultado |
|---|---|---|
| RF-01 (a) | Cada rol entra; clave mala, cuenta inexistente o inactiva dan el mismo error | Pasa |
| RF-01 (b) | Después de salir, el mismo token recibe 401 | Pasa |
| RF-02 (b) | Recepcionista y médico reciben 403 en `/api/v1/usuarios`; sin token, 401 | Pasa |
| RF-03 (c) | Una cuenta desactivada no entra ni continúa | Pasa |
| RNF-04 | La base guarda la contraseña con bcrypt y del token solo la huella SHA-256 | Pasa |
| RNF-12 | La sesión vence por inactividad y por duración | Pasa |

13 pruebas de la API contra PostgreSQL ([salida](pruebas_API_2026-12-31.txt)) y 5 de la web. También se entró desde el navegador con Docker encendido.

**Decisiones**
- La firma del JWT se adaptó de ARTISYNC (licencia MIT; Bone, Carvajal, Figueroa y Rios). No se usa Redis: la sesión se guarda en PostgreSQL.
- El rol se lee de la base en cada petición. Si cambia, el permiso cambia al momento.
- Las enumeraciones usan mayúsculas en Java (A10) y se traducen al texto de la base (A9). No se modificó el A9.
- Se entra con nombre de usuario, como en el A9 y el A10. El prototipo del A13 dice «Correo electrónico».

**Pendiente**
- Aprobar los plazos de sesión (AO-08). Los actuales son provisionales: 30 minutos de inactividad y 8 horas en total.
- RF-02 (a), que un médico no vea la agenda de otro: se prueba cuando exista la agenda.
- Límite de intentos fallidos: el SRS no lo pide y no está hecho.
- HTTPS (RNF-03), con el despliegue del A31.
- Probar en la computadora de otro integrante.
- Revisión técnica formal.

**Ajuste a los Estándares de desarrollo v2.1 (31/12/2026)**
- Carpetas `controller`, `service`, `repository` y `core`, `features` (ED-01, ED-02).
- Checkstyle, ESLint y GitHub Actions (ED-06, ED-23).
- Rutas con `/api/v1/` y documentación OpenAPI (ED-19). El A12 las muestra sin `/v1`.
- Registro de accesos rechazados, sin datos de la persona (ED-20).
