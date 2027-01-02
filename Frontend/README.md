# NEXORA · Capa de presentación

Versión documental 0.2.0 · 02/01/2027 · Incluye la gestión de pacientes (A19).
Esta revisión organiza el frontend existente, introduce formularios por funcionalidad y documenta la comprobación ED-01 a ED-25 en MATRIZ.md.

## Instalación y ejecución

Usar Node 24.15.0 o superior dentro de 24.x, npm 11, Angular 22.3, TypeScript 6, Tailwind CSS 4.3 y RxJS 7.8.
Desde Frontend con acceso al registro npm, ejecutar en orden:

```sh
npm ci
npm start
```

Abrir http://localhost:4200. Login y cuentas requieren la API de A17 y A18 en localhost:8080 y una cuenta habilitada.
La sesión se mantiene en memoria. Al recargar se debe iniciar sesión otra vez.
Para la pantalla sin cuenta usar /confirmar#valido en desarrollo. También se reconocen utilizado, vencido y revocado.
Otros fragmentos representan enlaces inválidos. Usar únicamente datos ficticios.

```sh
npm run verificar
npm run lint
npm test -- --watch=false
npm run build
```

Se ejecutaron 27 comprobaciones locales con Node 24.13.0, Angular 22.0.2 y TypeScript 6.0.3 en un directorio aislado.
Todas pasaron. La compilación anterior solo cubrió la copia independiente. Se requiere validar el conjunto integrado con Angular 22.3.
La compilación integrada se detuvo por falta de @lucide/angular en la caché local. Los comandos de build, ESLint y Vitest no pudieron arrancar.
No se verificaron el resultado visual, la interacción real en navegador, la API en ejecución ni la canalización de GitHub.

## Organización y extensión

Angular constituye la presentación. Spring Boot conserva negocio, permisos y datos.
En src/app, core agrupa sesión, menú, errores y comunicación. shared/components contiene panel y logo-nexora.
core conserva el marco. features incluye acceso, cuentas y contiene campos y acciones por módulo.
Para agregar una vista, definir su configuración Vista, registrarla en vistas.ts y declarar los roles de menú en core/menu.ts.
Crear una ruta independiente si el flujo exige interacción propia. Añadir pruebas de permisos y estados antes del PR.
Aplicar ED-01 a ED-25 sin cambios, TypeScript estricto, dos espacios, UTF-8, máximo 120 caracteres y selectores app-.

## Integración pendiente

La base se encuentra en src/entornos/base.ts. Los proxies conservan las rutas nativas de Spring.
Se debe validar la integración contra Spring antes de desplegar.

| Cliente | Servidor o estado |
|---|---|
| POST auth/login y auth/logout, GET auth/sesion | /api/v1/auth/login, /api/v1/auth/logout y /api/v1/auth/sesion |
| GET y POST usuarios, GET usuarios/roles, PATCH usuarios/{id} | /api/v1/usuarios y subrutas |
| GET y POST pacientes, PUT pacientes/{id}/contacto | /api/v1/pacientes (A19) |
| GET, POST y PATCH de agenda, excepciones y alertas | Propuesta de interfaz en core/recursos.ts. Confirmar identificadores, paginación, DTO y conflictos con cada responsable |
| GET reportes | Pendiente de totales por médico y período, separados por resultado |
| POST enlaces/consultas y enlaces/respuestas | Propuesta de código en cuerpo y decisión explícita. El servidor debe validar versión, vigencia y uso único |

Las rutas de la tabla son relativas a /api/v1/. Las pendientes carecen de contrato definitivo.
desarrollo.ts activa el simulador mediante reemplazo de archivo. entorno.ts de producción no lo registra.
Los registros simulados se pierden al recargar. Las vistas de agenda ofrecen día o siete días consecutivos en listado.
Los reportes usan un ejemplo, sin agregación real. El médico debe recibir únicamente sus citas y alertas.
El servidor debe verificar duplicidad por tipo y número, disponibilidad, permisos por recurso, asistencia, autorizaciones,
cancelaciones, historial, correo y cambios simultáneos. Confirmar longitudes y formatos de teléfono y cédula en el contrato.
En agenda y excepciones, las referencias a médico y paciente son provisionales. Sustituir por identificadores de catálogos autorizados.
No liberar hasta disponer de OpenAPI y verificar la integración completa.

## Diseño y usabilidad

Se consultaron el SRS adjunto, la migración física, los controladores y el prototipo v2 del repositorio.
Los adjuntos v3 y Logo Nexora solo devolvieron texto visible. La fuente Inter y Lucide proceden de las dependencias del equipo.
El SVG y sus tiempos son provisionales. Pendiente cotejar con los originales .

| Heurística | Interfaz y problema | Cambio |
|---|---|---|
| Visibilidad | Lista sin respuesta | Carga, resultados, vacío y error separados |
| Lenguaje | Agenda con términos técnicos | Acciones en español y estado No asistió |
| Control | Formularios con cambios | Volver y confirmar descarte |
| Consistencia | Estilos dispersos | Tokens y panel reutilizable |
| Prevención | Cancelación accidental | Motivo y confirmación antes de enviar |
| Reconocimiento | Contacto opcional ambiguo | Agrupación y etiquetas visibles |
| Eficiencia | Búsqueda lenta | Filtro por identificación o apellido |
| Minimalismo | Exposición de identificación | Máscara en listado simulado |
| Recuperación | Error de carga | Mensaje breve y reintento |
| Ayuda | Enlaces públicos | Estado del enlace y decisiones explícitas |

Verificar a 360, 768 y 1440 px, recorrer con Tab y Mayús+Tab, probar Escape y retorno de foco, activar movimiento reducido
y comprobar que no se repite la entrada del logo al escribir. Revisar contraste de todos los estados.
