-- NEXORA - A14. Permisos de la API sobre el esquema nexora.
-- El dueño de las tablas (DB_USER) solo lo usa Flyway. La API entra con otro usuario,
-- miembro de este rol: no puede borrar filas, alterar tablas ni desactivar triggers.
-- El usuario con contraseña lo crea BD/usuario_api.sql, porque una migración no lleva claves.

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'nexora_permisos_api') THEN
        CREATE ROLE nexora_permisos_api NOLOGIN;
    END IF;
END $$;

GRANT USAGE ON SCHEMA nexora TO nexora_permisos_api;

-- Sin DELETE: las bajas son por estado (A9, sin borrado físico).
GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA nexora TO nexora_permisos_api;

-- Los roles solo cambian por migración y el historial es de solo inserción.
REVOKE INSERT, UPDATE ON nexora.rol FROM nexora_permisos_api;
REVOKE UPDATE ON nexora.historial_cita FROM nexora_permisos_api;

-- Las tablas de migraciones futuras reciben los mismos permisos.
ALTER DEFAULT PRIVILEGES IN SCHEMA nexora
    GRANT SELECT, INSERT, UPDATE ON TABLES TO nexora_permisos_api;
