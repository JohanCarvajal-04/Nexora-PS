# A16. Entorno Docker Compose: registro de trabajo

Responsable: Alejandro Pallo. Plazo en el cronograma: 25 al 28/12/2026.

## 26/12/2026

**Hecho**
- `docker-compose.yml` con PostgreSQL 18.7, Flyway 13.15.0 y Mailpit 1.35.1.
- `.env.example`, `.gitignore` y pasos de uso en el `README.md` principal.
- Script del A9 copiado sin cambios como `V1__esquema_inicial.sql`.

**Pruebas**

| Prueba | Resultado |
|---|---|
| Encender desde cero | Se crean las 18 tablas |
| Pruebas de integridad del A9 | 103 de 103 pasan ([salida](pruebas_integridad_A9_2026-12-26.txt)) |
| Apagar y encender | Los datos se conservan |
| Correo de prueba | Llega a Mailpit |

**Problema encontrado y corregido**
- El usuario de la base se llamaba igual que el esquema (`nexora`) y Flyway fallaba al encender por segunda vez. Se cambió a `nexora_app`.

**Pendiente**
- Confirmar con Johan (A14) que el script del A9 es el definitivo.
- Probar en la computadora de otro integrante.
- Revisión técnica formal.
- Agregar la API y la página web cuando exista su código.
