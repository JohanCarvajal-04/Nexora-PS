# Nexora-PS

Sistema web de gestión de citas médicas. Grupo BONE, UTEQ.

## Entorno de desarrollo (A16)

Se necesita Docker Desktop encendido.

1. Solo la primera vez, copiar `.env.example` como `.env` y cambiar la clave:

   ```
   cp .env.example .env
   ```

2. Encender:

   ```
   docker compose up -d
   ```

| Servicio | Dirección |
|---|---|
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

La API y la página web se agregarán al Compose cuando exista su código.
