-- NEXORA - A14. Datos ficticios para desarrollo y demostración. NO usar en producción:
-- crea cuentas con una clave conocida.
--
-- Cuentas: admin.prueba, recepcion.prueba, medico.vega, medico.lara (medico.inactivo no entra).
-- Clave de todas: Prueba-A14-2026
--
-- Las personas son inventadas. Las cédulas empiezan en 99, provincia que no existe, y los
-- correos usan example.com, dominio reservado para ejemplos.
-- Las fechas se calculan desde el día de carga: hay citas pasadas, de hoy y futuras.
\set ON_ERROR_STOP on
SET search_path TO nexora, public;
SET client_min_messages TO warning;

DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM medico) OR EXISTS (SELECT 1 FROM paciente) THEN
        RAISE EXCEPTION 'La base ya tiene médicos o pacientes: no se cargó nada';
    END IF;
END $$;

-- 1. Cuentas (bcrypt, RNF-04)
INSERT INTO usuario (id_rol, nombre_usuario, credencial_derivada, estado)
SELECT r.id_rol, d.usuario, '$2a$10$I1O64.Eu5.XT1CNxvBg13OYqRHkjA/Xi7BxSGds5R0HCLHPonMAAm', d.estado
FROM (VALUES
    ('Administrador', 'admin.prueba',     'Activo'),
    ('Recepcionista', 'recepcion.prueba', 'Activo'),
    ('Médico',        'medico.vega',      'Activo'),
    ('Médico',        'medico.lara',      'Activo'),
    ('Médico',        'medico.inactivo',  'Inactivo')) d(rol, usuario, estado)
JOIN rol r ON r.nombre = d.rol;

-- 2. Catálogos y médicos
INSERT INTO especialidad (nombre) VALUES ('Medicina general'), ('Pediatría'), ('Cardiología');
INSERT INTO tipo_consulta (nombre) VALUES ('Primera consulta'), ('Seguimiento');

INSERT INTO medico (id_usuario, id_especialidad, nombres, apellidos, estado)
SELECT u.id_usuario, e.id_especialidad, d.nombres, d.apellidos, d.estado
FROM (VALUES
    ('medico.vega',     'Medicina general', 'Andrea',  'Vega Prueba',  'Activo'),
    ('medico.lara',     'Pediatría',        'Mateo',   'Lara Prueba',  'Activo'),
    (NULL,              'Cardiología',      'Lucía',   'Mora Prueba',  'Activo'),    -- sin cuenta
    ('medico.inactivo', 'Medicina general', 'Esteban', 'Ríos Prueba',  'Inactivo')) d(usuario, especialidad, nombres, apellidos, estado)
JOIN especialidad e ON e.nombre = d.especialidad
LEFT JOIN usuario u ON u.nombre_usuario = d.usuario;

INSERT INTO duracion_consulta (id_medico, id_tipo_consulta, duracion_minutos)
SELECT m.id_medico, t.id_tipo_consulta,
       CASE WHEN t.nombre = 'Seguimiento' THEN 20 WHEN m.apellidos LIKE 'Lara%' THEN 30 ELSE 40 END
FROM medico m CROSS JOIN tipo_consulta t;

-- Lunes a viernes; Vega tiene además una franja de sábado desactivada.
INSERT INTO horario_atencion (id_medico, dia_semana, hora_inicio, hora_fin, estado)
SELECT m.id_medico, dia, f.inicio::time, f.fin::time, 'Activo'
FROM (VALUES ('Vega%', '08:00', '12:00'), ('Vega%', '14:00', '17:00'),
             ('Lara%', '08:00', '13:00'), ('Mora%', '15:00', '19:00')) f(medico, inicio, fin)
JOIN medico m ON m.apellidos LIKE f.medico
CROSS JOIN generate_series(1, 5) dia
UNION ALL
SELECT id_medico, 6, '08:00', '12:00', 'Inactivo' FROM medico WHERE apellidos LIKE 'Vega%';

-- 3. Pacientes
INSERT INTO paciente (tipo_identificacion, numero_identificacion, nombres, apellidos, fecha_nacimiento, direccion, telefono, correo) VALUES
    ('Cedula',    '9900000001', 'Ana',      'Prueba Alcívar',  '1988-03-14', 'Calle Ficticia 1',  '0990000001', 'ana.prueba@example.com'),
    ('Cedula',    '9900000002', 'Bruno',    'Prueba Bravo',    '1975-07-02', 'Calle Ficticia 2',  '0990000002', 'bruno.prueba@example.com'),
    ('Cedula',    '9900000003', 'Carla',    'Prueba Cedeño',   '2016-11-20', 'Calle Ficticia 3',  '0990000003', 'carla.prueba@example.com'),
    ('Cedula',    '9900000004', 'Diego',    'Prueba Durán',    '2019-01-09', 'Calle Ficticia 4',  '0990000004', 'diego.prueba@example.com'),
    ('Cedula',    '9900000005', 'Elena',    'Prueba Espinoza', '1992-05-27', 'Calle Ficticia 5',  '0990000005', 'elena.prueba@example.com'),
    ('Cedula',    '9900000006', 'Fabián',   'Prueba Franco',   '1960-09-30', 'Calle Ficticia 6',  '0990000006', 'fabian.prueba@example.com'),
    ('Cedula',    '9900000007', 'Gabriela', 'Prueba Gómez',    '1983-12-05', 'Calle Ficticia 7',  '0990000007', 'gabriela.prueba@example.com'),
    ('Cedula',    '9900000008', 'Hugo',     'Prueba Herrera',  '2014-04-18', 'Calle Ficticia 8',  '0990000008', 'hugo.prueba@example.com'),
    ('Pasaporte', 'PRUEBA0009', 'Irene',    'Prueba Ibarra',   '1979-08-11', 'Calle Ficticia 9',  '0990000009', 'irene.prueba@example.com'),
    ('Cedula',    '9900000010', 'Joel',     'Prueba Jaramillo','2018-02-23', 'Calle Ficticia 10', '0990000010', 'joel.prueba@example.com'),
    ('Cedula',    '9900000011', 'Karen',    'Prueba León',     '2012-06-16', 'Calle Ficticia 11', '0990000011', NULL),   -- sin correo
    ('Cedula',    '9900000012', 'Luis',     'Prueba Macías',   '1955-10-01', 'Calle Ficticia 12', '0990000012', 'luis.prueba@example.com');

INSERT INTO contacto_alternativo (id_paciente, nombre, telefono, autorizacion_uso, fecha_autorizacion)
SELECT p.id_paciente, d.nombre, d.telefono, d.autoriza, now() - interval '30 days'
FROM (VALUES ('9900000003', 'Marta Prueba', '0990000103', true),
             ('9900000011', 'Nora Prueba',  '0990000111', true),
             ('9900000012', 'Omar Prueba',  '0990000112', false)) d(numero, nombre, telefono, autoriza)
JOIN paciente p ON p.numero_identificacion = d.numero;

-- 4. Funciones temporales: siguen los pasos de los diagramas A12 y desaparecen al terminar.

-- Día laborable n contado desde hoy: 0 es hoy (o el lunes, si es fin de semana), -1 el anterior.
CREATE FUNCTION pg_temp.momento(n int, hora text) RETURNS timestamptz LANGUAGE sql AS $$
    WITH hoy AS (SELECT (now() AT TIME ZONE 'America/Guayaquil')::date AS f),
    dias AS (
        SELECT f + i AS d, row_number() OVER (PARTITION BY i >= 0 ORDER BY abs(i)) AS k, i >= 0 AS futuro
        FROM hoy, generate_series(-30, 60) i WHERE extract(isodow FROM f + i) < 6)
    SELECT (d + hora::time) AT TIME ZONE 'America/Guayaquil' FROM dias
    WHERE futuro = (n >= 0) AND k = CASE WHEN n >= 0 THEN n + 1 ELSE -n END
$$;

CREATE FUNCTION pg_temp.evento(p_cita bigint, p_tipo text, p_antes text, p_usuario text, p_fecha timestamptz,
                               p_valores_antes jsonb DEFAULT NULL, p_valores jsonb DEFAULT NULL) RETURNS void LANGUAGE sql AS $$
    INSERT INTO nexora.historial_cita (id_usuario, id_cita, tipo_evento, estado_anterior, estado_nuevo,
        valores_anteriores, valores_nuevos, tipo_actor, fecha_hora, version_cita)
    SELECT (SELECT id_usuario FROM nexora.usuario WHERE nombre_usuario = p_usuario), id_cita, p_tipo, p_antes, estado,
        p_valores_antes, p_valores, CASE WHEN p_usuario = 'paciente' THEN 'Paciente' ELSE 'Usuario' END, p_fecha, version
    FROM nexora.cita WHERE id_cita = p_cita
$$;

-- Enlace, correo inicial y recordatorio de la versión actual (SD-05).
CREATE FUNCTION pg_temp.avisar(p_cita bigint, p_fecha timestamptz, p_falla boolean DEFAULT false) RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    c nexora.cita%ROWTYPE; v_correo text; v_enlace bigint; v_notificacion bigint; v_intento bigint;
    v_recordatorio timestamptz;
BEGIN
    SELECT * INTO c FROM nexora.cita WHERE id_cita = p_cita;
    SELECT correo INTO v_correo FROM nexora.paciente WHERE id_paciente = c.id_paciente;
    -- La huella es inventada: estos enlaces no se pueden abrir.
    INSERT INTO nexora.enlace_confirmacion (id_cita, version_cita, token_hash, id_clave, fecha_emision, fecha_expiracion)
    VALUES (c.id_cita, c.version, encode(sha256(convert_to(format('prueba-%s-%s', c.id_cita, c.version), 'UTF8')), 'hex'),
            'prueba', p_fecha, c.fecha_hora_inicio)
    RETURNING id_enlace INTO v_enlace;

    INSERT INTO nexora.notificacion (id_cita, id_enlace, tipo, fecha_programada, estado)
    VALUES (c.id_cita, v_enlace, 'Inicial', p_fecha, CASE WHEN v_correo IS NULL OR p_falla THEN 'Fallida' ELSE 'Enviada' END)
    RETURNING id_notificacion INTO v_notificacion;
    INSERT INTO nexora.intento_envio (id_notificacion, fecha_hora, correo_destino, resultado, detalle)
    VALUES (v_notificacion, p_fecha, v_correo,
            CASE WHEN v_correo IS NULL OR p_falla THEN 'Fallido' ELSE 'Exitoso' END,
            CASE WHEN v_correo IS NULL THEN 'Paciente sin correo' WHEN p_falla THEN 'Servidor de correo no disponible' END)
    RETURNING id_intento INTO v_intento;
    IF v_correo IS NULL OR p_falla THEN
        INSERT INTO nexora.alerta (id_cita, id_intento, tipo, fecha_generacion)
        VALUES (c.id_cita, v_intento, CASE WHEN v_correo IS NULL THEN 'SinCorreo' ELSE 'FalloEnvio' END, p_fecha);
    END IF;

    -- RF-23: solo si la cita se creó con más de siete días de anticipación.
    v_recordatorio := c.fecha_hora_inicio - interval '7 days';
    IF v_correo IS NOT NULL AND v_recordatorio > p_fecha THEN
        INSERT INTO nexora.notificacion (id_cita, id_enlace, tipo, fecha_programada, estado)
        VALUES (c.id_cita, v_enlace, 'Recordatorio', v_recordatorio,
                CASE WHEN v_recordatorio <= now() THEN 'Enviada' ELSE 'Pendiente' END)
        RETURNING id_notificacion INTO v_notificacion;
        IF v_recordatorio <= now() THEN
            INSERT INTO nexora.intento_envio (id_notificacion, fecha_hora, correo_destino, resultado)
            VALUES (v_notificacion, v_recordatorio, v_correo, 'Exitoso');
        END IF;
    END IF;
END $$;

CREATE FUNCTION pg_temp.registrar(p_medico text, p_paciente text, p_tipo text, p_inicio timestamptz, p_fecha timestamptz,
                                  p_solicitud bigint DEFAULT NULL, p_falla boolean DEFAULT false, p_preferente date DEFAULT NULL)
RETURNS bigint LANGUAGE plpgsql AS $$
DECLARE v_cita bigint;
BEGIN
    INSERT INTO nexora.cita (id_medico, id_paciente, id_tipo_consulta, id_solicitud, fecha_hora_inicio, fecha_hora_fin,
                             motivo_codigo, fecha_preferente, fecha_registro)
    SELECT m.id_medico, p.id_paciente, t.id_tipo_consulta, p_solicitud, p_inicio, p_inicio + make_interval(mins => d.duracion_minutos),
           CASE WHEN t.nombre = 'Seguimiento' THEN 'CONTROL' ELSE 'CONSULTA' END, p_preferente, p_fecha
    FROM nexora.medico m JOIN nexora.duracion_consulta d USING (id_medico) JOIN nexora.tipo_consulta t USING (id_tipo_consulta),
         nexora.paciente p
    WHERE m.apellidos LIKE p_medico || '%' AND t.nombre = p_tipo AND p.numero_identificacion = p_paciente
    RETURNING id_cita INTO STRICT v_cita;
    PERFORM pg_temp.evento(v_cita, 'Creacion', NULL, 'recepcion.prueba', p_fecha);
    PERFORM pg_temp.avisar(v_cita, p_fecha, p_falla);
    RETURN v_cita;
END $$;

-- Respuesta del paciente (SD-06): primero se consume el enlace y después cambia la cita.
CREATE FUNCTION pg_temp.responder(p_cita bigint, p_respuesta text, p_fecha timestamptz) RETURNS void LANGUAGE plpgsql AS $$
DECLARE v_antes text;
BEGIN
    SELECT estado INTO v_antes FROM nexora.cita WHERE id_cita = p_cita;
    UPDATE nexora.enlace_confirmacion e SET estado = 'Usado', respuesta = p_respuesta, fecha_respuesta = p_fecha
    FROM nexora.cita c WHERE c.id_cita = p_cita AND e.id_cita = c.id_cita AND e.version_cita = c.version;
    UPDATE nexora.cita SET estado = CASE p_respuesta WHEN 'Confirmar' THEN 'Confirmada' ELSE 'Cancelada' END,
        motivo_cancelacion = CASE p_respuesta WHEN 'Rechazar' THEN 'Rechazo del paciente' END
    WHERE id_cita = p_cita;
    -- El recordatorio es solo para citas sin respuesta.
    UPDATE nexora.notificacion SET estado = 'Cancelada' WHERE id_cita = p_cita AND estado = 'Pendiente';
    PERFORM pg_temp.evento(p_cita, CASE p_respuesta WHEN 'Confirmar' THEN 'Confirmacion' ELSE 'Rechazo' END, v_antes, 'paciente', p_fecha);
END $$;

-- Asistencia (SD-11). El enlace sin respuesta queda vencido.
CREATE FUNCTION pg_temp.asistencia(p_cita bigint, p_estado text, p_usuario text) RETURNS void LANGUAGE plpgsql AS $$
DECLARE v_antes text; v_fin timestamptz;
BEGIN
    SELECT estado, fecha_hora_fin INTO v_antes, v_fin FROM nexora.cita WHERE id_cita = p_cita;
    UPDATE nexora.enlace_confirmacion SET estado = 'Expirado' WHERE id_cita = p_cita AND estado = 'Vigente';
    UPDATE nexora.cita SET estado = p_estado WHERE id_cita = p_cita;
    PERFORM pg_temp.evento(p_cita, CASE p_estado WHEN 'Atendida' THEN 'Atencion' ELSE 'Inasistencia' END, v_antes, p_usuario, v_fin);
END $$;

-- 5. Citas
DO $$
DECLARE
    v bigint; v_solicitud bigint; v_bloqueo bigint; v_fin timestamptz;
    ahora timestamptz := now();
BEGIN
    -- Pasadas
    v := pg_temp.registrar('Vega', '9900000001', 'Primera consulta', pg_temp.momento(-5, '09:00'), pg_temp.momento(-5, '09:00') - interval '10 days');
    PERFORM pg_temp.responder(v, 'Confirmar', pg_temp.momento(-5, '09:00') - interval '5 days');
    PERFORM pg_temp.asistencia(v, 'Atendida', 'medico.vega');
    v := pg_temp.registrar('Vega', '9900000002', 'Seguimiento', pg_temp.momento(-4, '10:00'), pg_temp.momento(-4, '10:00') - interval '10 days');
    PERFORM pg_temp.asistencia(v, 'No asistio', 'medico.vega');
    v := pg_temp.registrar('Lara', '9900000003', 'Primera consulta', pg_temp.momento(-3, '08:30'), pg_temp.momento(-3, '08:30') - interval '4 days');
    PERFORM pg_temp.responder(v, 'Confirmar', pg_temp.momento(-3, '08:30') - interval '3 days');
    PERFORM pg_temp.asistencia(v, 'Atendida', 'medico.lara');
    v := pg_temp.registrar('Lara', '9900000004', 'Primera consulta', pg_temp.momento(-2, '09:00'), pg_temp.momento(-2, '09:00') - interval '6 days');
    PERFORM pg_temp.responder(v, 'Rechazar', pg_temp.momento(-2, '09:00') - interval '4 days');

    -- Hoy (o el próximo lunes)
    v := pg_temp.registrar('Vega', '9900000001', 'Seguimiento', pg_temp.momento(0, '08:00'), ahora - interval '3 days');
    PERFORM pg_temp.responder(v, 'Confirmar', ahora - interval '2 days');
    v := pg_temp.registrar('Vega', '9900000005', 'Primera consulta', pg_temp.momento(0, '09:00'), ahora - interval '3 days');
    v := pg_temp.registrar('Vega', '9900000006', 'Primera consulta', pg_temp.momento(0, '10:00'), ahora - interval '3 days');
    PERFORM pg_temp.responder(v, 'Confirmar', ahora - interval '2 days');
    v := pg_temp.registrar('Lara', '9900000008', 'Seguimiento', pg_temp.momento(0, '08:00'), ahora - interval '3 days');

    -- Sobrecupo autorizado y usado, sobre la cita de las 10:00 (SD-09)
    INSERT INTO nexora.solicitud_excepcional (id_usuario_solicitante, id_usuario_autorizador, id_medico, id_paciente, id_tipo_consulta,
        fecha_hora_inicio, fecha_hora_fin, justificacion, fecha_solicitud, estado, motivo_decision, fecha_decision)
    SELECT s.id_usuario, a.id_usuario, m.id_medico, p.id_paciente, t.id_tipo_consulta, pg_temp.momento(0, '10:00'),
        pg_temp.momento(0, '10:00') + interval '40 minutes', 'Caso prioritario de demostración', ahora - interval '2 days',
        'Autorizada', 'Se autoriza por prioridad', ahora - interval '40 hours'
    FROM nexora.usuario s, nexora.usuario a, nexora.medico m, nexora.paciente p, nexora.tipo_consulta t
    WHERE s.nombre_usuario = 'recepcion.prueba' AND a.nombre_usuario = 'admin.prueba' AND m.apellidos LIKE 'Vega%'
      AND p.numero_identificacion = '9900000007' AND t.nombre = 'Primera consulta'
    RETURNING id_solicitud INTO STRICT v_solicitud;
    v := pg_temp.registrar('Vega', '9900000007', 'Primera consulta', pg_temp.momento(0, '10:00'), ahora - interval '1 day', v_solicitud);
    UPDATE nexora.solicitud_excepcional SET fecha_utilizacion = ahora - interval '1 day' WHERE id_solicitud = v_solicitud;

    -- Una solicitud pendiente y otra denegada
    INSERT INTO nexora.solicitud_excepcional (id_usuario_solicitante, id_usuario_autorizador, id_medico, id_paciente, id_tipo_consulta,
        fecha_hora_inicio, fecha_hora_fin, justificacion, fecha_solicitud, estado, motivo_decision, fecha_decision)
    SELECT s.id_usuario, CASE WHEN d.estado = 'Denegada' THEN a.id_usuario END, m.id_medico, p.id_paciente, t.id_tipo_consulta,
        pg_temp.momento(3, '09:00'), pg_temp.momento(3, '09:20'), d.justificacion, ahora - interval '5 hours', d.estado, d.motivo,
        CASE WHEN d.estado = 'Denegada' THEN ahora - interval '4 hours' END
    FROM (VALUES ('9900000006', 'Pendiente', 'Control que no puede esperar', NULL),
                 ('9900000012', 'Denegada', 'Prefiere ese horario', 'Hay horarios libres el mismo día')) d(numero, estado, justificacion, motivo)
    JOIN nexora.paciente p ON p.numero_identificacion = d.numero, nexora.usuario s, nexora.usuario a, nexora.medico m, nexora.tipo_consulta t
    WHERE s.nombre_usuario = 'recepcion.prueba' AND a.nombre_usuario = 'admin.prueba' AND m.apellidos LIKE 'Vega%' AND t.nombre = 'Seguimiento';

    -- Reprogramada del día 2 al 3 (SD-07)
    v := pg_temp.registrar('Vega', 'PRUEBA0009', 'Primera consulta', pg_temp.momento(2, '09:00'), ahora - interval '1 day',
                           p_preferente => (pg_temp.momento(3, '09:00') AT TIME ZONE 'America/Guayaquil')::date);
    UPDATE nexora.cita SET fecha_hora_inicio = pg_temp.momento(3, '09:00'), fecha_hora_fin = pg_temp.momento(3, '09:40'), version = 2
    WHERE id_cita = v;
    PERFORM pg_temp.evento(v, 'Reprogramacion', 'Programada', 'recepcion.prueba', ahora - interval '6 hours',
        jsonb_build_object('fecha_hora_inicio', pg_temp.momento(2, '09:00'), 'fecha_hora_fin', pg_temp.momento(2, '09:40')),
        jsonb_build_object('fecha_hora_inicio', pg_temp.momento(3, '09:00'), 'fecha_hora_fin', pg_temp.momento(3, '09:40')));
    PERFORM pg_temp.avisar(v, ahora - interval '6 hours');

    -- Sin correo: alerta para recepción (RF-25)
    v := pg_temp.registrar('Lara', '9900000011', 'Seguimiento', pg_temp.momento(2, '11:00'), ahora - interval '1 day');

    -- Afectada por una ausencia registrada después (SD-03)
    v := pg_temp.registrar('Lara', '9900000010', 'Primera consulta', pg_temp.momento(4, '10:00'), ahora - interval '2 days');
    INSERT INTO nexora.bloqueo (id_medico, tipo, fecha_hora_inicio, fecha_hora_fin, motivo, fecha_registro)
    SELECT id_medico, 'Ausencia', pg_temp.momento(4, '08:00'), pg_temp.momento(4, '13:00'), 'Permiso personal', ahora - interval '3 hours'
    FROM nexora.medico WHERE apellidos LIKE 'Lara%' RETURNING id_bloqueo INTO STRICT v_bloqueo;
    INSERT INTO nexora.alerta (id_cita, id_bloqueo, tipo, fecha_generacion) VALUES (v, v_bloqueo, 'CitaAfectada', ahora - interval '3 hours');
    PERFORM pg_temp.evento(v, 'Afectacion', 'Programada', 'admin.prueba', ahora - interval '3 hours');

    -- Cancelada por recepción (SD-08)
    v := pg_temp.registrar('Vega', '9900000002', 'Seguimiento', pg_temp.momento(6, '15:00'), ahora - interval '1 day');
    UPDATE nexora.cita SET estado = 'Cancelada', motivo_cancelacion = 'El paciente llamó para cancelar' WHERE id_cita = v;
    PERFORM pg_temp.evento(v, 'Cancelacion', 'Programada', 'recepcion.prueba', ahora - interval '5 hours');

    -- Correo fallido
    v := pg_temp.registrar('Lara', '9900000004', 'Seguimiento', pg_temp.momento(7, '09:00'), ahora - interval '8 hours', p_falla => true);

    -- Confirmada y luego rechazada por el paciente
    v := pg_temp.registrar('Mora', '9900000005', 'Primera consulta', pg_temp.momento(8, '16:00'), ahora - interval '1 day');
    PERFORM pg_temp.responder(v, 'Confirmar', ahora - interval '20 hours');
    PERFORM pg_temp.responder(v, 'Rechazar', ahora - interval '2 hours');

    -- Con recordatorio pendiente
    v := pg_temp.registrar('Vega', '9900000012', 'Primera consulta', pg_temp.momento(12, '09:00'), ahora - interval '1 day');

    -- Feriado general, sin citas afectadas
    INSERT INTO nexora.bloqueo (tipo, fecha_hora_inicio, fecha_hora_fin, motivo)
    VALUES ('Feriado', pg_temp.momento(15, '00:00'), pg_temp.momento(15, '00:00') + interval '1 day', 'Feriado de demostración');
END $$;

\echo Datos ficticios cargados. Citas por estado:
SELECT estado, count(*) AS citas FROM cita GROUP BY estado ORDER BY estado;
