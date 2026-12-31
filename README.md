# Nexora-PS

Sistema web de gestión de citas médicas. Grupo BONE, UTEQ.

## Entorno de desarrollo (A16)

Se necesita Docker Desktop encendido.

1. Solo la primera vez, copiar `.env.example` como `.env`, cambiar `DB_PASSWORD` y llenar `JWT_CLAVE` (mínimo 32 caracteres) y `ADMIN_CLAVE`:

   ```
   cp .env.example .env
   ```

2. Encender:

   ```
   docker compose up -d --build
   ```

3. Abrir http://localhost:4200 y entrar con `ADMIN_USUARIO` y `ADMIN_CLAVE`.

| Servicio | Dirección |
|---|---|
| Página web | http://localhost:4200 |
| API | http://localhost:8080/api/v1 |
| Documentación de la API (OpenAPI) | http://localhost:8080/swagger-ui.html |
| PostgreSQL 18 | `localhost:5432`, esquema `nexora` |
| Correo de prueba (Mailpit) | http://localhost:8025 (SMTP en el puerto 1025) |

Flyway crea las tablas con los archivos de `Backend/src/main/resources/db/migration` y se detiene. Es normal que aparezca como `Exited (0)`.

Un cambio en la base va en un archivo nuevo (`V2__...sql`); no se edita uno que ya se ejecutó.

| Acción | Comando |
|---|---|
| Ver el estado | `docker compose ps -a` |
| Apagar sin perder datos | `docker compose down` |
| Reiniciar desde cero (**borra los datos**) | `docker compose down -v` y luego `docker compose up -d` |

Si un puerto está ocupado, se cambia en `.env`.

Quien ya tenía un `.env` del A16 debe agregarle `JWT_CLAVE` y `ADMIN_CLAVE`.

## Cómo agregar un módulo

**API (`Backend`, Java 25 y Spring Boot).** Tres capas, en `ec.edu.uteq.nexora`:

| Paquete | Qué va |
|---|---|
| `controller` | Controladores. Reciben, validan y llaman al servicio |
| `service` | Servicios con las reglas y sus excepciones |
| `repository` | Entidades y repositorios |
| `security` | Revisión del JWT y de la sesión. No hace falta tocarlo |

- Las rutas empiezan con `/api/v1/` y usan el recurso en plural.
- Toda ruta exige sesión. El rol se pide en el controlador: `@PreAuthorize("hasRole('RECEPCIONISTA')")`. Los roles son `ADMINISTRADOR`, `RECEPCIONISTA` y `MEDICO`.
- Para saber quién hace la petición: `@AuthenticationPrincipal UsuarioAutenticado usuario`.
- Para responder un error: lanzar `DatosNoValidosException` (400), `NoEncontradoException` (404) o `ConflictoException` (409) desde el servicio.
- `UsuarioController` y la pantalla `cuentas` (A18) sirven de ejemplo completo.
- Las enumeraciones se escriben como en `EstadoSesion`: nombre en mayúsculas (A10) y `@EnumeratedValue` con el texto que acepta la base (A9).

**Web (`Frontend`, Angular 22 y Tailwind).** Crear el componente en `src/app/features/<módulo>` y ponerlo en `app.routes.ts` en lugar de `Pendiente`. En `core/menu.ts` se marca `lista: true` para que aparezca disponible en el inicio. El token se agrega solo. Lo global va en `core` y los componentes que se repiten en `shared/components` (`app-aviso`, `app-avatar`). Los íconos son de Lucide. Los colores son los tokens de `styles.css` (`bg-principal`, `text-error`…).

Para programar la web viendo los cambios al momento: `npm install` y `npm start` en `Frontend`, con el puerto cambiado si el 4200 está ocupado (`npm start -- --port 4300`).

## Pruebas

```
docker compose -f docker-compose.pruebas.yml run --rm pruebas
docker compose -f docker-compose.pruebas.yml down
```

Usan una base temporal; no tocan los datos de desarrollo. El primer comando también corre Checkstyle.

Las de la web, en `Frontend`: `npm run format`, `npm run lint` y `npm test`.

GitHub Actions corre todo esto en cada Pull Request (`.github/workflows/ci.yml`).

## Cómo subir cambios

Según los estándares ED-21 y ED-22: rama `feature/...` o `fix/...`, mensajes con Conventional Commits y Pull Request aprobado por otro integrante.
