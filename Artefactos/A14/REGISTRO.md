# A14. Implementación de la base de datos: registro de trabajo

Responsable: Johan Carvajal. Plazo en el cronograma: 22 al 24/12/2026.

## 31/12/2026

**Punto de partida**
- El esquema del A9 v2 ya estaba en el repositorio como `V1__esquema_inicial.sql` (A16), sin diferencias con el original, y los roles en `V2__roles.sql` (A17). No se modificó ninguno.

**Hecho**
- `V3__permisos_api.sql` y `BD/usuario_api.sql`: la API deja de entrar como dueña de la base y usa un usuario limitado.
- `BD/datos_prueba.sql`: 5 cuentas, 4 médicos, 12 pacientes y 16 citas ficticias en los cinco estados, con sobrecupo, reprogramación, ausencia y alertas. Las fechas se calculan desde el día de carga.
- Pruebas de integridad del A9 adaptadas: insertaban el rol Administrador, que ahora crea V2. Las 103 comprobaciones no cambiaron.
- Pruebas nuevas de permisos, concurrencia y fallo inducido.
- Respaldo, restauración y comparación (`BD/bd.sh`), y `docker-compose.bd.yml` para usarlos sin cambiar el Compose del A16.

**Pruebas**

| Requisito | Qué se probó | Resultado |
|---|---|---|
| Reglas del A9 | 103 pruebas de integridad con V1, V2 y V3 | 103 de 103 |
| RNF-11 | 20 sesiones a la vez en el mismo horario | 1 registrada, 19 rechazadas |
| RNF-11 | Fallo inducido a mitad del registro | No queda ninguna cita parcial |
| Permisos | 12 operaciones que la API necesita y 15 que no debe poder hacer | 27 de 27 |
| RNF-10 | Respaldar, restaurar y comparar filas, restricciones, índices, triggers, funciones y permisos | Iguales |
| RNF-10 | Encender el sistema con la base restaurada y entrar | Pasa |
| RNF-10 | Restaurar en un servidor nuevo y entrar como la API (PostgreSQL 19) | Pasa |
| Flyway | V1, V2 y V3 desde cero; al encender de nuevo no repite ninguna | Pasa |
| API | Con el usuario limitado: entrar, salir, crear y desactivar cuentas, permisos por rol | Pasa |
| API | Pruebas automáticas del A17 y A18 con V3 aplicada | 31 de 31 |
| Datos | Carga simulada en los siete días de la semana (PostgreSQL 19) | Pasa |

Salidas: [pruebas](pruebas_BD_2026-12-31.txt), [respaldo](prueba_respaldo_2026-12-31.txt) y [API](prueba_API_2026-12-31.txt).

**Entorno de las pruebas**
- Docker con PostgreSQL 18.7 y Flyway 13.15.0, sobre una copia de `main` (8f1c694) más los archivos del A14.
- Las filas marcadas con PostgreSQL 19 se hicieron antes, en instancias temporales de Windows.

**Decisiones**
- La API no tiene permiso de borrado: el A9 da de baja por estado. Si un módulo necesita borrar, se concede en una migración.
- Los datos ficticios van fuera de `db/migration` para que no lleguen a producción.
- La restauración crea siempre una base nueva; no sobrescribe.

**Pendiente**
- Acordar con Alejandro el uso de `docker-compose.bd.yml` y avisar que V3 queda ocupado.
- Aprobar la lista real de especialidades. Las del script son de ejemplo.
- Aprobar frecuencia, RPO y RTO del respaldo (AO-09). Hoy se ejecuta a mano.
- Probar en la computadora de otro integrante.
- Revisión técnica formal.
