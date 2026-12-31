# Base de datos (A14)

El esquema está en `Backend/src/main/resources/db/migration`. Aquí están el usuario de la API, los datos de prueba, las pruebas y el respaldo.

## Preparar

Agregar al `.env`:

```
DB_API_USER=nexora_api
DB_API_PASSWORD=otra_clave_distinta
```

Si PostgreSQL también está instalado en Windows, ocupa el puerto 5432: poner otro en `DB_PORT`, por ejemplo 5433.

Encender usando los dos archivos de Compose:

```
docker compose -f docker-compose.yml -f docker-compose.bd.yml up -d --build
```

`usuario-api` aparece como `Exited (0)`: crea el usuario y termina.

| Usuario | Quién lo usa | Qué puede |
|---|---|---|
| `DB_USER` (`nexora_app`) | Flyway y las tareas de abajo | Todo; es el dueño de las tablas |
| `DB_API_USER` (`nexora_api`) | La API | Leer, insertar y actualizar. No borra, no cambia tablas, roles ni el historial |

## Tareas

```
docker compose -f docker-compose.yml -f docker-compose.bd.yml run --rm bd <tarea>
```

| Tarea | Qué hace |
|---|---|
| `datos-prueba` | Carga datos ficticios. No hace nada si ya hay médicos o pacientes |
| `probar` | Pruebas de integridad, permisos y concurrencia en una base temporal |
| `respaldar` | Guarda la base en `BD/respaldos` |
| `restaurar ARCHIVO [BASE]` | Restaura en una base nueva; nunca sobre una existente |
| `comparar BASE1 BASE2` | Compara contenido y estructura |
| `probar-respaldo` | Respalda, restaura en una base temporal y compara |

Las cuentas y la clave de prueba están al inicio de `datos_prueba.sql`. **No cargarlo en producción.**

## Recuperar la base

1. `restaurar ARCHIVO` crea `nexora_restaurada`.
2. En el `.env`, cambiar `DB_NAME=nexora_restaurada`.
3. Encender de nuevo. La base anterior queda intacta.

Los respaldos contienen datos personales. No se suben al Git y deben copiarse a otro equipo: si se daña el disco, se pierden junto con la base.

## Cambiar el esquema

Crear la siguiente migración (`V4__...sql`); no editar una que ya se ejecutó. Las tablas nuevas reciben solas los permisos de la API. Después, ejecutar `probar`.
