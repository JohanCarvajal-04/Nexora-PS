-- NEXORA - A14. Crea o actualiza el usuario con el que la API entra a la base.
-- Se puede repetir: si ya existe, solo renueva su clave y sus límites.
\set ON_ERROR_STOP on
\getenv usuario DB_API_USER
\getenv clave DB_API_PASSWORD

SELECT :'usuario' = current_user AS mismo_usuario \gset
\if :mismo_usuario
    DO $$ BEGIN RAISE EXCEPTION 'DB_API_USER debe ser distinto de DB_USER'; END $$;
\endif

SELECT format('CREATE ROLE %I', :'usuario')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'usuario') \gexec

ALTER ROLE :"usuario" LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
    PASSWORD :'clave';
GRANT nexora_permisos_api TO :"usuario";
\echo Usuario de la API listo: :usuario
