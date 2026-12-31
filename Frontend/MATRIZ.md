# NEXORA · Matriz de cumplimiento de la capa de presentación

Versión 0.1.0 · 31/12/2026 · Rama `feature/presentacion`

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
|ED-06|Análisis estático|Sí|Parcial|strict y strictTemplates activos. La compilación alternativa previa no cubre la integración completa. ESLint configurado en eslint.config.js, pendiente de instalación y ejecución.|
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
|ED-20|Excepciones y registro técnico|Compartido|Parcial|core/errores.ts y sesion.ts. Registro por método y estado, sin cuerpos ni URL. Falta validar errores y registros Spring.|
|ED-21|Control de versiones|Equipo|Parcial|Rama independiente feature/presentacion basada en 77d99a3. Falta confirmar protección, estrategia de ramas y publicación SemVer.|
|ED-22|Revisión de código|Equipo|Pendiente|Se requiere Issue, PR, aprobación independiente y resolución de observaciones antes de integrar.|
|ED-23|Integración y entorno reproducible|Equipo|Parcial|.github/workflows/ci.yml, package-lock.json y Dockerfile. Falta ejecutar CI, configurar controles obligatorios.|
|ED-24|Pruebas y criterios de calidad|Sí|Parcial|pruebas/verificar.mjs y archivos spec.ts. Faltan Vitest oficial, pruebas integradas, interfaz y revisión de defectos críticos y altos.|
|ED-25|Documentación técnica|Sí|Parcial|README.md y matriz versionados. Contratos provisionales documentados. OpenAPI final pendiente.|
