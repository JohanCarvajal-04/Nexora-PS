# NEXORA · Matriz de cumplimiento de la capa de presentación

Versión 0.3.0 · 02/01/2027 · Actualiza la sección del A19 y las filas ED-06, ED-08, ED-09, ED-20, ED-23 y ED-24. La tabla general es del 31/12/2026, rama `feature/presentacion`

Fuente normativa íntegra: NEXORA, Estándares de desarrollo de software, versión 2.1 del 17/12/2026, páginas 1 a 7.
Los nombres reproducen los del documento vigente. Las evidencias describen esta implementación y no sustituyen ninguna disposición.
Las rutas se leen desde Frontend o desde src/app cuando identifican un componente.

**Dictamen provisional.** 21 estándares tienen alcance directo, compartido o de equipo. Cuatro pertenecen a la capa de datos.
No se autoriza la liberación con verificaciones pendientes. Ningún estándar se modificó ni se propone cambiarlo.

| Código | Estándar | Aplica | Evaluación | Evidencia y pendientes |
|---|---|---|---|---|
|ED-01|Separación de responsabilidades|Sí|Aplicado|src/app/features, core/recursos.ts y HttpClient. Sin acceso a PostgreSQL.|
|ED-02|Organización del repositorio|Sí|Parcial|core y shared/components en Angular. El repositorio conserva Frontend y Backend con mayúscula y la estructura heredada de documentos y migraciones. Requiere coordinación global.|
|ED-03|Nomenclatura de código|Sí|Revisado|LogoNexora, Campo, fechaLocal, ESTADOS y app-panel. Archivos propios en kebab-case y nombres convencionales de Angular.|
|ED-04|Formato y estilo|Sí|Revisado|.editorconfig, .prettierrc y Prettier 3.8.4. Comprobación de longitud en src.|
|ED-05|Legibilidad y modularidad|Sí|Parcial|Definiciones por funcionalidad, constructor de controles y servicio de recursos. Pendiente revisión independiente de mantenibilidad.|
|ED-06|Análisis estático|Sí|Cumple|strict y strictTemplates activos. ESLint y compilación con Angular 22.3 sin errores.|
|ED-07|Nomenclatura de base de datos|No|Fuera de capa|Corresponde a los objetos PostgreSQL. Sin cambios SQL.|
|ED-08|Integridad de datos|No|Fuera de capa|La restricción de identificación corresponde a la base. El simulador no sustituye la unicidad.|
|ED-09|Migraciones reproducibles|No|Fuera de capa|Flyway pertenece al backend. Sin cambios de migración.|
|ED-10|Acceso a datos|No|Fuera de capa|JPA y transacciones competen al servidor. Angular usa HTTP.|
|ED-11|Sistema de diseño centralizado|Sí|Aplicado|src/styles.css, Tailwind, paleta ED-11, fuente Inter local y espaciado. Pendiente inspección visual final.|
|ED-12|Componentes e iconografía|Sí|Parcial|Panel y logo en shared/components. Radios en styles.css. LucidePlus de @lucide/angular. Pendiente cotejar el logo original.|
|ED-13|Formularios y retroalimentación|Sí|Parcial|Reactive Forms, formularios de pacientes y cuentas, mensajes de campo y estados en panel.html. Falta probar todos los estados en navegador.|
|ED-14|Adaptabilidad y accesibilidad|Sí|Parcial|Reglas sm y md, dialog nativo, foco visible y movimiento reducido. Cinco pares cromáticos verificados. Falta teclado, lector de pantalla y tamaños reales.|
|ED-15|Validación de entradas|Compartido|Parcial|panel/formulario.ts y pruebas/verificar.mjs. Se exige el par de identificación y autorización de contacto. Contratos y Jakarta pendientes del servidor.|
|ED-16|Autenticación y autorización|Compartido|Parcial|core/sesion.ts, menu.ts y app.routes.ts. El servidor debe limitar cada recurso al titular autorizado y verificar el rol.|
|ED-17|Protección de credenciales y secretos|Compartido|Parcial|Token en memoria y limpieza de claves. Sin claves reales en el cambio. Hash y variables de servidor sin evaluar.|
|ED-18|Protección de comunicaciones y datos|Compartido|Parcial|Interpolación Angular, cabecera Bearer limitada y datos ficticios. Pendientes HTTPS, CORS, CSRF y expiración en despliegue.|
|ED-19|Convenciones de API|Compartido|Parcial|src/entornos/base.ts, proxy.conf.json y nginx.conf. Interfaz /api/v1/ nativa de A17/A18. Faltan OpenAPI y validación integral.|
|ED-20|Excepciones y registro técnico|Compartido|Parcial|core/errores.ts y sesion.ts. Registro por método y estado, sin cuerpos ni URL. mensaje() sustituye los textos en inglés de Spring hasta que la API responda en español.|
|ED-21|Control de versiones|Equipo|Parcial|Rama independiente feature/presentacion basada en 77d99a3. Falta confirmar protección, estrategia de ramas y publicación SemVer.|
|ED-22|Revisión de código|Equipo|Pendiente|Se requiere Issue, PR, aprobación independiente y resolución de observaciones antes de integrar.|
|ED-23|Integración y entorno reproducible|Equipo|Parcial|.github/workflows/ci.yml, package-lock.json y Dockerfile. CI se ejecuta en cada PR. Falta configurar controles obligatorios.|
|ED-24|Pruebas y criterios de calidad|Sí|Parcial|pruebas/verificar.mjs y archivos spec.ts. Vitest se ejecuta en CI. Falta la revisión de defectos críticos y altos.|
|ED-25|Documentación técnica|Sí|Parcial|README.md y matriz versionados. Contratos provisionales documentados. OpenAPI final pendiente.|

## A19 · Gestión de pacientes (02/01/2027)

Evalúa solo el módulo de pacientes, en sus tres capas. Las pruebas están en `Artefactos/A19/REGISTRO.md`.

| Código | Evaluación | Evidencia |
|---|---|---|
|ED-01|Cumple|`PacienteController`, `PacienteService` y `PacienteRepository`; en la web, `features/pacientes` solo usa HTTP.|
|ED-02|Parcial|El módulo sigue la estructura actual. Los nombres de las carpetas raíz son un pendiente general.|
|ED-03|Cumple|Checkstyle sin observaciones; archivos en kebab-case y selector `app-pacientes`.|
|ED-04|Cumple|Prettier y Checkstyle sin observaciones.|
|ED-05|Cumple|Servicio HTTP, formulario y pantalla separados. Se retiró el código de pacientes del panel genérico.|
|ED-06|Cumple|ESLint y Checkstyle sin observaciones; TypeScript estricto.|
|ED-07|No cumple, heredado|El A9 aprobado usa tablas en singular y no nombra las claves primarias. El A19 no crea objetos en la base.|
|ED-08|Cumple|`uq_paciente_identificacion`, `uq_contacto_paciente`, `fk_contacto_paciente` y `ck_paciente_tipo_identificacion` (V5). Probado con dos registros a la vez.|
|ED-09|Cumple|`V5__tipo_identificacion.sql`; las migraciones V1 a V4 no se tocaron.|
|ED-10|Cumple|Consultas JPA con parámetros y `@Transactional` en registro y actualización.|
|ED-11|Cumple|Solo tokens de `styles.css` y fuente Inter.|
|ED-12|Cumple|`app-avatar`, `app-aviso` e íconos de Lucide; radios de 12, 16 y 24 px.|
|ED-13|Cumple|Reactive Forms, error por campo y estados de carga, vacío, éxito y error, con pruebas.|
|ED-14|Parcial|Etiquetas visibles y foco visible. Búsqueda, registro y edición completos solo con teclado. Revisión a 360 y 1280 px. Falta lector de pantalla. Al registrar desde una búsqueda sin resultados, el foco vuelve al inicio de la página.|
|ED-15|Cumple|`formulario-paciente.ts` en la web; Jakarta Bean Validation y reglas del servicio en la API.|
|ED-16|Cumple|`@PreAuthorize` en cada operación. Pruebas de 401 y 403 por rol.|
|ED-17|Cumple|El módulo no maneja claves ni las incluye en el código.|
|ED-18|Parcial|Datos ficticios, y datos reducidos para el médico. Falta HTTPS, en el A31.|
|ED-19|Cumple|`/api/v1/pacientes`, con DTO y códigos 200, 201, 400, 401, 403, 404 y 409. Publicado en OpenAPI.|
|ED-20|Cumple|Errores con `ManejadorErrores`. Los registros de la API y Nginx no guardan la identificación.|
|ED-21|Cumple|Rama `feature/a19-gestion-pacientes` y Conventional Commits.|
|ED-22|Pendiente|Falta la aprobación de otro integrante en el Pull Request.|
|ED-23|Parcial|Las comprobaciones `api` y `web` pasaron en GitHub Actions (PR #40, commit 5dcfae9). Falta confirmar que GitHub bloquee la integración si fallan.|
|ED-24|Cumple|49 pruebas de la API, 8 de la web y recorrido en navegador.|
|ED-25|Cumple|Registro del A19, README y esta matriz.|
