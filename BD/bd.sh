#!/bin/bash
# NEXORA - A14. Tareas de la base de datos. Se ejecuta dentro del servicio "bd".
set -euo pipefail
cd "$(dirname "$0")"
export PGCLIENTENCODING=UTF8
MIGRACIONES="${MIGRACIONES:-/migraciones}"

TEMPORAL="nexora_temporal_$(date +%s)_$RANDOM"   # base de las pruebas; se borra al terminar

ayuda() {
    cat <<'TXT'
Tareas:
  datos-prueba               carga los datos ficticios (solo si no hay médicos ni pacientes)
  probar                     pruebas de integridad, permisos y concurrencia en una base temporal
  respaldar                  guarda la base en BD/respaldos
  restaurar ARCHIVO [BASE]   restaura en una base nueva (por defecto nexora_restaurada)
  comparar BASE1 BASE2       compara contenido y estructura de dos bases
  probar-respaldo            respalda, restaura en una base temporal y compara
TXT
}

ejecutar() { psql -X -q -v ON_ERROR_STOP=1 "$@"; }

existe() { [ "$(psql -XAt -d postgres -v b="$1" <<< "SELECT count(*) FROM pg_database WHERE datname = :'b'")" = 1 ]; }

borrar_temporal() { dropdb --if-exists --force "$TEMPORAL" 2>/dev/null || true; }

# Los roles son del servidor y no van en el respaldo: en un servidor nuevo hay que crearlo.
crear_rol_permisos() {
    ejecutar -d postgres -c "DO \$\$ BEGIN IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'nexora_permisos_api') THEN CREATE ROLE nexora_permisos_api NOLOGIN; END IF; END \$\$"
}

# Una línea por tabla (filas y huella del contenido) y otra por tipo de objeto.
resumen() {
    ejecutar -At -d "$1" <<'SQL'
-- Al restaurar, PostgreSQL reescribe los IN (...) con otros paréntesis y conversiones de texto.
CREATE FUNCTION pg_temp.simple(text) RETURNS text LANGUAGE sql AS
$$ SELECT regexp_replace($1, '::(character varying|text)(\[\])?|[()]', '', 'g') $$;
SELECT format('SELECT %L, count(*), md5(coalesce(string_agg(t::text, chr(10) ORDER BY t::text), '''')) FROM %I.%I t',
              schemaname || '.' || tablename, schemaname, tablename)
FROM pg_tables WHERE schemaname IN ('nexora', 'public') ORDER BY 1 \gexec
SELECT 'restricciones', count(*), md5(string_agg(conrelid::regclass || conname || pg_temp.simple(pg_get_constraintdef(oid)), chr(10) ORDER BY conrelid::regclass::text, conname))
FROM pg_constraint WHERE connamespace = 'nexora'::regnamespace;
SELECT 'indices', count(*), md5(string_agg(pg_temp.simple(indexdef), chr(10) ORDER BY indexname)) FROM pg_indexes WHERE schemaname = 'nexora';
SELECT 'triggers', count(*), md5(string_agg(pg_get_triggerdef(t.oid) || tgenabled::text, chr(10) ORDER BY tgname))
FROM pg_trigger t JOIN pg_class c ON c.oid = tgrelid WHERE NOT tgisinternal AND relnamespace = 'nexora'::regnamespace;
SELECT 'funciones', count(*), md5(string_agg(prosrc, chr(10) ORDER BY proname)) FROM pg_proc WHERE pronamespace = 'nexora'::regnamespace AND prolang = (SELECT oid FROM pg_language WHERE lanname = 'plpgsql');
SELECT 'permisos', count(*), md5(string_agg(grantee || table_name || privilege_type, chr(10) ORDER BY grantee, table_name, privilege_type))
FROM information_schema.role_table_grants WHERE table_schema = 'nexora';
SQL
}

comparar() {
    resumen "$1" > /tmp/a; resumen "$2" > /tmp/b
    column -t -s '|' /tmp/a 2>/dev/null || cat /tmp/a
    if diff /tmp/a /tmp/b; then
        echo "IGUALES: $1 y $2"
    else
        echo "DIFERENTES: $1 y $2" >&2; return 1
    fi
}

respaldar() {
    mkdir -p respaldos
    ARCHIVO="respaldos/nexora_$(date +%Y%m%d_%H%M%S).dump"
    pg_dump --format=custom --file="$ARCHIVO.parcial"
    pg_restore --list "$ARCHIVO.parcial" > /dev/null   # el archivo se puede leer
    mv "$ARCHIVO.parcial" "$ARCHIVO"
    echo "Respaldo creado: BD/$ARCHIVO ($(stat -c %s "$ARCHIVO") bytes)"
}

restaurar() {
    local archivo="respaldos/$(basename "$1")" base="${2:-nexora_restaurada}"
    [ -f "$archivo" ] || { echo "No existe BD/$archivo" >&2; return 1; }
    if existe "$base"; then
        echo "La base $base ya existe: elige otro nombre. No se cambió nada." >&2; return 1
    fi
    crear_rol_permisos
    createdb --template=template0 "$base"
    pg_restore --exit-on-error --single-transaction --dbname="$base" "$archivo"
    echo "Restaurado BD/$archivo en la base $base"
}

concurrencia() {
    ejecutar -d "$TEMPORAL" <<'SQL'
SET search_path TO nexora, public;
INSERT INTO especialidad (nombre) VALUES ('Prueba');
INSERT INTO medico (id_especialidad, nombres, apellidos) SELECT id_especialidad, 'A', 'A' FROM especialidad;
INSERT INTO tipo_consulta (nombre) VALUES ('Prueba');
INSERT INTO horario_atencion (id_medico, dia_semana, hora_inicio, hora_fin) SELECT id_medico, 1, '08:00', '12:00' FROM medico;
INSERT INTO paciente (tipo_identificacion, numero_identificacion, nombres, apellidos, fecha_nacimiento, direccion, telefono)
VALUES ('Cedula', '1', 'P', 'P', '1990-01-01', 'd', 't');
SQL
    local cita="INSERT INTO nexora.cita (id_medico, id_paciente, id_tipo_consulta, fecha_hora_inicio, fecha_hora_fin, motivo_codigo)
        SELECT id_medico, id_paciente, id_tipo_consulta, '2030-01-07 09:00-05', '2030-01-07 09:30-05', 'M1'
        FROM nexora.medico, nexora.paciente, nexora.tipo_consulta"
    # Todas esperan la misma hora para insertar a la vez; pg_sleep mantiene abierta la transacción.
    local hora; hora=$(psql -XAt -d "$TEMPORAL" -c "SELECT clock_timestamp() + interval '3 s'")
    rm -f /tmp/sesion.*
    for i in $(seq 20); do
        psql -X -q -v ON_ERROR_STOP=1 -v VERBOSITY=sqlstate -d "$TEMPORAL" \
            -c "SELECT pg_sleep_until('$hora')" -c "BEGIN; $cita; SELECT pg_sleep(0.3); COMMIT" > /dev/null 2> "/tmp/sesion.$i" &
    done
    wait
    local citas rechazos
    citas=$(psql -XAt -d "$TEMPORAL" -c "SELECT count(*) FROM nexora.cita")
    rechazos=$(cat /tmp/sesion.* | grep -c 23P01 || true)
    echo "Concurrencia: 20 sesiones en el mismo horario -> $citas registrada, $rechazos rechazadas (23P01)"
    [ "$citas" = 1 ] && [ "$rechazos" = 19 ] || { echo "FALLA la prueba de concurrencia" >&2; return 1; }

    # Fallo a mitad de la transacción: la cita se guarda, el historial falla y no queda nada.
    if psql -X -q -v ON_ERROR_STOP=1 -d "$TEMPORAL" -c "BEGIN; ${cita//2030-01-07 09/2030-01-07 10};
        INSERT INTO nexora.historial_cita (id_cita, tipo_evento, tipo_actor, version_cita) SELECT max(id_cita), 'Inventado', 'Sistema', 1 FROM nexora.cita; COMMIT" 2> /tmp/fallo; then
        echo "FALLA: el error inducido no se produjo" >&2; return 1
    fi
    grep -q ck_historial_tipo_evento /tmp/fallo || { cat /tmp/fallo >&2; return 1; }
    citas=$(psql -XAt -d "$TEMPORAL" -c "SELECT count(*) FROM nexora.cita")
    echo "Fallo inducido: citas parciales -> $((citas - 1))"
    [ "$citas" = 1 ] || { echo "FALLA la prueba de fallo inducido" >&2; return 1; }
}

probar() {
    trap borrar_temporal EXIT
    createdb --template=template0 "$TEMPORAL"
    local m
    for m in $(ls "$MIGRACIONES"/V*.sql | sort -V); do
        echo "Aplicando $(basename "$m")"
        ejecutar --single-transaction -d "$TEMPORAL" -f "$m" > /dev/null
    done
    # El filtro quita las filas vacías que devuelve cada llamada de prueba.
    ejecutar -d "$TEMPORAL" -f pruebas_integridad.sql | sed "/^ \(probar\|igual\) *\r\?$/,/^\r\?$/d"
    ejecutar -d "$TEMPORAL" -f pruebas_permisos.sql
    concurrencia
    echo "TODAS LAS PRUEBAS PASAN"
}

probar_respaldo() {
    trap borrar_temporal EXIT
    respaldar
    restaurar "$ARCHIVO" "$TEMPORAL"
    comparar "$PGDATABASE" "$TEMPORAL"
}

tarea="${1:-ayuda}"; shift || true
case "$tarea" in
    usuario-api)     ejecutar -f usuario_api.sql ;;
    datos-prueba)    ejecutar --single-transaction -f datos_prueba.sql ;;
    probar)          probar ;;
    respaldar)       respaldar ;;
    restaurar)       [ $# -ge 1 ] || { ayuda; exit 1; }; restaurar "$@" ;;
    comparar)        [ $# -eq 2 ] || { ayuda; exit 1; }; comparar "$@" ;;
    probar-respaldo) probar_respaldo ;;
    ayuda)           ayuda ;;
    *)               ayuda; exit 1 ;;
esac
