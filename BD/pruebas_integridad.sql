-- NEXORA A14 - Pruebas de integridad del A9, adaptadas a V2__roles.sql. Requiere las migraciones y ningún dato.
-- Todo ocurre en una transaccion que termina en ROLLBACK: no deja datos.
-- Uso: docker compose -f docker-compose.yml -f docker-compose.bd.yml run --rm bd probar
-- Si una prueba falla, o el script se interrumpe, psql termina con codigo 3 (0 si todo pasa).
\set ON_ERROR_STOP on
\set QUIET on
BEGIN;
SET search_path TO nexora, public;
CREATE TEMP TABLE resultado (n int GENERATED ALWAYS AS IDENTITY, prueba text, esperado text, obtenido text);
-- p_error: SQLSTATE, o SQLSTATE:restriccion; 'OK' si debe aceptarse.
CREATE FUNCTION pg_temp.probar(p_nombre text, p_error text, p_sql text) RETURNS void LANGUAGE plpgsql AS $$
DECLARE c text; e text := 'OK';
BEGIN
  BEGIN EXECUTE p_sql;
  EXCEPTION WHEN OTHERS THEN
    GET STACKED DIAGNOSTICS c = CONSTRAINT_NAME;
    e := SQLSTATE || CASE WHEN position(':' in p_error) > 0 THEN ':' || c ELSE '' END;
  END;
  INSERT INTO resultado (prueba, esperado, obtenido) VALUES (p_nombre, p_error, e);
END $$;
CREATE FUNCTION pg_temp.igual(p_nombre text, p_esperado text, p_obtenido text) RETURNS void LANGUAGE sql AS
$$ INSERT INTO resultado (prueba, esperado, obtenido) VALUES (p_nombre, p_esperado, coalesce(p_obtenido,'(nulo)')) $$;
-- Las secuencias no se revierten con ROLLBACK: se reinician dentro de la transaccion.
DO $d$ DECLARE r record; BEGIN
  FOR r IN SELECT table_name t, column_name c FROM information_schema.columns
           WHERE table_schema='nexora' AND is_identity='YES' AND table_name<>'rol' LOOP
    EXECUTE format('ALTER TABLE nexora.%I ALTER COLUMN %I RESTART', r.t, r.c);
  END LOOP; END $d$;
-- Lunes 2030-01-07, hora de Guayaquil
CREATE FUNCTION pg_temp.h(p text) RETURNS timestamptz LANGUAGE sql AS
$$ SELECT ('2030-01-07 ' || p || '-05')::timestamptz $$;
CREATE FUNCTION pg_temp.cita(m int, a text, b text, s int DEFAULT NULL, p int DEFAULT 1) RETURNS text LANGUAGE sql AS
$$ SELECT format('INSERT INTO cita(id_medico,id_paciente,id_tipo_consulta,id_solicitud,fecha_hora_inicio,fecha_hora_fin,motivo_codigo) VALUES (%s,%s,1,%s,%L,%L,''M1'')', m, p, coalesce(s::text,'NULL'), pg_temp.h(a), pg_temp.h(b)) $$;

-- El rol 1 (Administrador) ya lo crea V2__roles.sql.
INSERT INTO usuario(id_rol,nombre_usuario,credencial_derivada) VALUES (1,'admin','x'),(1,'medico1','x');
INSERT INTO especialidad(nombre) VALUES ('General');
INSERT INTO medico(id_usuario,id_especialidad,nombres,apellidos) VALUES (2,1,'A','A'),(NULL,1,'B','B'),(NULL,1,'C','C');
INSERT INTO tipo_consulta(nombre) VALUES ('Primera consulta'),('Seguimiento');
INSERT INTO horario_atencion(id_medico,dia_semana,hora_inicio,hora_fin) VALUES (1,1,'08:00','18:00'),(2,1,'08:00','12:00');
INSERT INTO paciente(tipo_identificacion,numero_identificacion,nombres,apellidos,fecha_nacimiento,direccion,telefono)
  VALUES ('Cedula','1','P','P','1990-01-01','d','t'),('Cedula','2','Q','Q','1990-01-01','d','t');

-- 1. Unicidad
SELECT pg_temp.probar('nombre_usuario unico','23505:uq_usuario_nombre_usuario',$q$INSERT INTO usuario(id_rol,nombre_usuario,credencial_derivada) VALUES (1,'admin','x')$q$);
SELECT pg_temp.probar('identificacion de paciente unica','23505:uq_paciente_identificacion',$q$INSERT INTO paciente(tipo_identificacion,numero_identificacion,nombres,apellidos,fecha_nacimiento,direccion,telefono) VALUES ('Cedula','1','Z','Z','1990-01-01','d','t')$q$);
SELECT pg_temp.probar('MEDICO.id_usuario unico','23505:uq_medico_id_usuario',$q$INSERT INTO medico(id_usuario,id_especialidad,nombres,apellidos) VALUES (2,1,'D','D')$q$);
SELECT pg_temp.probar('duracion por medico y tipo','OK',$q$INSERT INTO duracion_consulta(id_medico,id_tipo_consulta,duracion_minutos) VALUES (1,1,30)$q$);
SELECT pg_temp.probar('duracion repetida','23505:uq_duracion_medico_tipo',$q$INSERT INTO duracion_consulta(id_medico,id_tipo_consulta,duracion_minutos) VALUES (1,1,45)$q$);
SELECT pg_temp.probar('sesion valida','OK',$q$INSERT INTO sesion(id_usuario,token_hash,fecha_expiracion) VALUES (1,'h',now()+interval '1 hour')$q$);
SELECT pg_temp.probar('SESION.token_hash unico','23505:uq_sesion_token_hash',$q$INSERT INTO sesion(id_usuario,token_hash,fecha_expiracion) VALUES (1,'h',now()+interval '1 hour')$q$);
SELECT pg_temp.probar('contacto alternativo','OK',$q$INSERT INTO contacto_alternativo(id_paciente,nombre,telefono,autorizacion_uso,fecha_autorizacion) VALUES (1,'c','t',true,now())$q$);
SELECT pg_temp.probar('un solo contacto por paciente','23505:uq_contacto_paciente',$q$INSERT INTO contacto_alternativo(id_paciente,nombre,telefono,autorizacion_uso,fecha_autorizacion) VALUES (1,'c','t',true,now())$q$);

-- 2. Dominios y cronologia
SELECT pg_temp.probar('estado de usuario fuera de catalogo','23514:ck_usuario_estado',$q$UPDATE usuario SET estado='Bloqueado' WHERE id_usuario=1$q$);
SELECT pg_temp.probar('duracion positiva','23514:ck_duracion_minutos',$q$INSERT INTO duracion_consulta(id_medico,id_tipo_consulta,duracion_minutos) VALUES (1,2,0)$q$);
SELECT pg_temp.probar('dia de semana 1-7','23514:ck_horario_dia',$q$INSERT INTO horario_atencion(id_medico,dia_semana,hora_inicio,hora_fin) VALUES (1,8,'08:00','09:00')$q$);
SELECT pg_temp.probar('hora_inicio < hora_fin','23514:ck_horario_rango',$q$INSERT INTO horario_atencion(id_medico,dia_semana,hora_inicio,hora_fin) VALUES (1,2,'09:00','09:00')$q$);
SELECT pg_temp.probar('franja superpuesta','23P01:ex_horario_sin_superposicion',$q$INSERT INTO horario_atencion(id_medico,dia_semana,hora_inicio,hora_fin) VALUES (1,1,'17:00','19:00')$q$);
SELECT pg_temp.probar('sesion: ultimo uso antes de emision','23514:ck_sesion_cronologia',$q$UPDATE sesion SET fecha_ultimo_uso=fecha_emision-interval '1 min'$q$);
SELECT pg_temp.probar('ausencia exige medico','23514:ck_bloqueo_ambito',$q$INSERT INTO bloqueo(tipo,fecha_hora_inicio,fecha_hora_fin,motivo) VALUES ('Ausencia',now(),now()+interval '1h','x')$q$);
SELECT pg_temp.probar('version inicial positiva','23514:ck_cita_version',replace(replace(pg_temp.cita(1,'08:00','08:30'),'motivo_codigo)','motivo_codigo,version)'),'''M1'')','''M1'',0)'));

-- 3. Agenda
SELECT pg_temp.probar('cita ordinaria (id 1 esperado)','OK',pg_temp.cita(1,'09:00','09:30'));
SELECT pg_temp.probar('cita superpuesta','23P01:ex_cita_sin_superposicion',pg_temp.cita(1,'09:15','09:45'));
SELECT pg_temp.probar('cita contigua','OK',pg_temp.cita(1,'09:30','10:00'));
SELECT pg_temp.probar('otro medico, misma hora','OK',pg_temp.cita(2,'09:00','09:30'));
SELECT pg_temp.probar('fuera de franja (hora local)','23514:tg_cita_validar_franja',pg_temp.cita(1,'17:45','18:15'));
SELECT pg_temp.probar('medico sin franjas','23514:tg_cita_validar_franja',pg_temp.cita(3,'09:00','09:30'));
SELECT pg_temp.probar('ausencia del medico 1, 14-15h','OK',format('INSERT INTO bloqueo(id_medico,tipo,fecha_hora_inicio,fecha_hora_fin,motivo) VALUES (1,''Ausencia'',%L,%L,''x'')',pg_temp.h('14:00'),pg_temp.h('15:00')));
SELECT pg_temp.probar('cita en bloqueo','23514:tg_cita_validar_bloqueo',pg_temp.cita(1,'14:30','15:00'));
DO $d$ BEGIN PERFORM set_config('t.c1',(SELECT id_cita::text FROM cita WHERE id_medico=1 AND fecha_hora_inicio=pg_temp.h('09:00')),false); END $d$;
DO $d$ BEGIN PERFORM set_config('t.c2',(SELECT id_cita::text FROM cita WHERE id_medico=1 AND fecha_hora_inicio=pg_temp.h('09:30')),false); END $d$;

-- 4. Sobrecupo
INSERT INTO solicitud_excepcional(id_usuario_solicitante,id_medico,id_paciente,id_tipo_consulta,fecha_hora_inicio,fecha_hora_fin,justificacion)
 VALUES (2,1,2,1,pg_temp.h('09:00'),pg_temp.h('09:30'),'urgente'),(2,1,2,1,pg_temp.h('14:00'),pg_temp.h('14:30'),'en bloqueo');
SELECT pg_temp.probar('solicitud pendiente no habilita','23514:tg_cita_validar_solicitud',pg_temp.cita(1,'09:00','09:30',1,2));
SELECT pg_temp.probar('decidir sin autorizador','23514:ck_solicitud_decision',$q$UPDATE solicitud_excepcional SET estado='Autorizada',fecha_decision=now(),motivo_decision='ok' WHERE id_solicitud=1$q$);
SELECT pg_temp.probar('decidir sin motivo','23514:ck_solicitud_decision',$q$UPDATE solicitud_excepcional SET estado='Autorizada',fecha_decision=now(),id_usuario_autorizador=1 WHERE id_solicitud=1$q$);
SELECT pg_temp.probar('autorizar','OK',$q$UPDATE solicitud_excepcional SET estado='Autorizada',fecha_decision=now(),id_usuario_autorizador=1,motivo_decision='ok'$q$);
SELECT pg_temp.probar('sobrecupo con otro intervalo','23514:tg_cita_validar_solicitud',pg_temp.cita(1,'09:00','09:45',1,2));
SELECT pg_temp.probar('sobrecupo sobre bloqueo','23514:tg_cita_validar_bloqueo',pg_temp.cita(1,'14:00','14:30',2,2));
SELECT pg_temp.probar('sobrecupo autorizado superpuesto','OK',pg_temp.cita(1,'09:00','09:30',1,2));
SELECT pg_temp.igual('autorizacion marcada como usada','true',(SELECT (autorizacion_utilizada AND fecha_utilizacion IS NOT NULL)::text FROM solicitud_excepcional WHERE id_solicitud=1));
SELECT pg_temp.probar('autorizacion reutilizada','23514:tg_cita_validar_solicitud',pg_temp.cita(1,'09:00','09:30',1,2));
SELECT pg_temp.probar('desmarcar uso no permite otra cita','23505:uq_cita_solicitud',$q$WITH u AS (UPDATE solicitud_excepcional SET autorizacion_utilizada=false,fecha_utilizacion=NULL WHERE id_solicitud=1) SELECT 1; $q$||pg_temp.cita(1,'09:00','09:30',1,2));
SELECT pg_temp.probar('reprogramar sobrecupo sobre cita activa','23P01:ex_cita_sin_superposicion',format('UPDATE cita SET fecha_hora_inicio=%L,fecha_hora_fin=%L,version=2 WHERE id_solicitud=1',pg_temp.h('09:30'),pg_temp.h('10:00')));
SELECT pg_temp.probar('reprogramar sobrecupo a hueco libre','OK',format('UPDATE cita SET fecha_hora_inicio=%L,fecha_hora_fin=%L,version=2 WHERE id_solicitud=1',pg_temp.h('16:00'),pg_temp.h('16:30')));
SELECT pg_temp.probar('ordinaria sobre un sobrecupo','23P01:ex_cita_sin_superposicion',pg_temp.cita(1,'16:15','16:45'));

-- 5. Enlace, version e invalidacion
CREATE FUNCTION pg_temp.enlace(c text, v int, tk text, venc text) RETURNS text LANGUAGE sql AS
$$ SELECT format('INSERT INTO enlace_confirmacion(id_cita,version_cita,token_hash,id_clave,fecha_expiracion) VALUES (%s,%s,%L,''k1'',%L)',c,v,tk,pg_temp.h(venc)) $$;
SELECT pg_temp.probar('enlace de version inexistente','23514:tg_enlace_validar',pg_temp.enlace(current_setting('t.c1'),2,'a','09:00'));
SELECT pg_temp.probar('enlace vence despues del inicio','23514:tg_enlace_validar',pg_temp.enlace(current_setting('t.c1'),1,'a','09:10'));
SELECT pg_temp.probar('enlace vigente','OK',pg_temp.enlace(current_setting('t.c1'),1,'a','09:00'));
SELECT pg_temp.probar('segundo enlace misma cita y version','23505',pg_temp.enlace(current_setting('t.c1'),1,'b','09:00'));
SELECT pg_temp.probar('ENLACE.token_hash unico','23505:uq_enlace_token_hash',pg_temp.enlace(current_setting('t.c2'),1,'a','09:30'));
SELECT pg_temp.probar('enlace de la cita 2','OK',pg_temp.enlace(current_setting('t.c2'),1,'c','09:30'));
SELECT pg_temp.probar('notificacion con enlace de otra cita','23503:fk_notificacion_enlace',format('INSERT INTO notificacion(id_cita,id_enlace,tipo,fecha_programada) SELECT %s,id_enlace,''Inicial'',now() FROM enlace_confirmacion WHERE token_hash=''c''',current_setting('t.c1')));
SELECT pg_temp.probar('notificacion con cita inexistente','23503:fk_notificacion_enlace',$q$INSERT INTO notificacion(id_cita,id_enlace,tipo,fecha_programada) SELECT 99999,id_enlace,'Inicial',now() FROM enlace_confirmacion WHERE token_hash='a'$q$);
SELECT pg_temp.probar('notificaciones correctas','OK',$q$INSERT INTO notificacion(id_cita,id_enlace,tipo,fecha_programada) SELECT id_cita,id_enlace,x,now() FROM enlace_confirmacion, unnest(ARRAY['Inicial','Recordatorio']) x$q$);
SELECT pg_temp.probar('notificacion duplicada','23505:uq_notificacion_enlace_tipo',$q$INSERT INTO notificacion(id_cita,id_enlace,tipo,fecha_programada) SELECT id_cita,id_enlace,'Inicial',now() FROM enlace_confirmacion$q$);
SELECT pg_temp.probar('confirmar cambiando version','23514:tg_cita_validar_version',format('UPDATE cita SET estado=''Confirmada'',version=2 WHERE id_cita=%s',current_setting('t.c1')));
SELECT pg_temp.probar('confirmar conserva version','OK',format('UPDATE cita SET estado=''Confirmada'' WHERE id_cita=%s',current_setting('t.c1')));
SELECT pg_temp.igual('confirmar no revoca el enlace','Vigente',(SELECT estado FROM enlace_confirmacion WHERE token_hash='a'));
SELECT pg_temp.probar('reprogramar sin subir version','23514:tg_cita_validar_version',format('UPDATE cita SET fecha_hora_inicio=%L,fecha_hora_fin=%L,estado=''Programada'' WHERE id_cita=%s',pg_temp.h('11:00'),pg_temp.h('11:30'),current_setting('t.c1')));
SELECT pg_temp.probar('reprogramar','OK',format('UPDATE cita SET fecha_hora_inicio=%L,fecha_hora_fin=%L,estado=''Programada'',version=2 WHERE id_cita=%s',pg_temp.h('11:00'),pg_temp.h('11:30'),current_setting('t.c1')));
SELECT pg_temp.igual('reprogramar revoca enlace','Revocado',(SELECT estado FROM enlace_confirmacion WHERE token_hash='a'));
SELECT pg_temp.igual('reprogramar cancela envios pendientes','0',(SELECT count(*)::text FROM notificacion WHERE id_cita=current_setting('t.c1')::int AND estado='Pendiente'));
SELECT pg_temp.probar('enlace nuevo para la version 2','OK',pg_temp.enlace(current_setting('t.c1'),2,'d','11:00'));
SELECT pg_temp.probar('cancelar sin motivo','23514:ck_cita_cancelacion',format('UPDATE cita SET estado=''Cancelada'' WHERE id_cita=%s',current_setting('t.c2')));
-- Orden del SD-06: primero se consume el enlace y despues se cancela la cita.
SELECT pg_temp.probar('rechazo del paciente: marca enlace Usado y cancela','OK',format($q$UPDATE enlace_confirmacion SET estado='Usado',respuesta='Rechazar',fecha_respuesta=now() WHERE token_hash='c'; UPDATE cita SET estado='Cancelada',motivo_cancelacion='Rechazo del paciente' WHERE id_cita=%s$q$,current_setting('t.c2')));
SELECT pg_temp.igual('cancelar por rechazo conserva el enlace Usado','Usado/Rechazar',(SELECT estado||'/'||respuesta FROM enlace_confirmacion WHERE token_hash='c'));
SELECT pg_temp.igual('cancelar cancela envios pendientes','0',(SELECT count(*)::text FROM notificacion WHERE id_cita=current_setting('t.c2')::int AND estado='Pendiente'));
SELECT pg_temp.probar('cancelada libera el intervalo','OK',pg_temp.cita(1,'09:30','10:00'));
SELECT pg_temp.probar('reactivar cita cancelada','23514:tg_cita_validar_estado',format('UPDATE cita SET estado=''Programada'',motivo_cancelacion=NULL WHERE id_cita=%s',current_setting('t.c2')));

-- 5b. Consumo unico del enlace ('c' esta Usado; 'a' esta Revocado)
SELECT pg_temp.probar('cambiar la respuesta de un enlace Usado','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET respuesta='Confirmar' WHERE token_hash='c'$q$);
SELECT pg_temp.probar('reabrir un enlace Usado','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET estado='Vigente',respuesta=NULL,fecha_respuesta=NULL WHERE token_hash='c'$q$);
SELECT pg_temp.probar('revocar un enlace Usado','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET estado='Revocado',respuesta=NULL,fecha_respuesta=NULL WHERE token_hash='c'$q$);
SELECT pg_temp.probar('responder un enlace Revocado','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET estado='Usado',respuesta='Confirmar',fecha_respuesta=now() WHERE token_hash='a'$q$);
SELECT pg_temp.probar('enlace Usado: UPDATE sin cambios (JPA)','OK',$q$UPDATE enlace_confirmacion SET estado=estado,respuesta=respuesta,fecha_respuesta=fecha_respuesta WHERE token_hash='c'$q$);
SELECT pg_temp.probar('enlace sin id_clave','23502',$q$INSERT INTO enlace_confirmacion(id_cita,version_cita,token_hash,fecha_expiracion) SELECT id_cita,version,'z',fecha_hora_inicio FROM cita LIMIT 1$q$);
-- Rechazar despues de confirmar (tabla 10 del SRS, A11)
SELECT pg_temp.probar('dos citas para rechazar tras confirmar','OK',pg_temp.cita(2,'11:00','11:30')||';'||pg_temp.cita(2,'11:30','12:00'));
DO $d$ BEGIN PERFORM set_config('t.c3',(SELECT id_cita::text FROM cita WHERE id_medico=2 AND fecha_hora_inicio=pg_temp.h('11:00')),false),
  set_config('t.c4',(SELECT id_cita::text FROM cita WHERE id_medico=2 AND fecha_hora_inicio=pg_temp.h('11:30')),false); END $d$;
SELECT pg_temp.probar('sus enlaces','OK',pg_temp.enlace(current_setting('t.c3'),1,'e','11:00')||';'||pg_temp.enlace(current_setting('t.c4'),1,'f','11:30'));
SELECT pg_temp.probar('confirmar ambas','OK',format($q$UPDATE enlace_confirmacion SET estado='Usado',respuesta='Confirmar',fecha_respuesta=now() WHERE token_hash IN ('e','f'); UPDATE cita SET estado='Confirmada' WHERE id_cita IN (%s,%s)$q$,current_setting('t.c3'),current_setting('t.c4')));
SELECT pg_temp.probar('rechazar tras confirmar cambiando ademas el token','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET respuesta='Rechazar',token_hash='zz' WHERE token_hash='e'$q$);
SELECT pg_temp.probar('rechazar tras confirmar','OK',format($q$UPDATE enlace_confirmacion SET respuesta='Rechazar',fecha_respuesta=now() WHERE token_hash='e'; UPDATE cita SET estado='Cancelada',motivo_cancelacion='Rechazo del paciente' WHERE id_cita=%s$q$,current_setting('t.c3')));
SELECT pg_temp.probar('confirmar tras rechazar','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET respuesta='Confirmar' WHERE token_hash='e'$q$);
SELECT pg_temp.probar('reprogramar la otra cita confirmada','OK',format('UPDATE cita SET estado=''Programada'',version=2,fecha_hora_inicio=%L,fecha_hora_fin=%L WHERE id_cita=%s',pg_temp.h('10:30'),pg_temp.h('11:00'),current_setting('t.c4')));
SELECT pg_temp.probar('rechazar con el enlace de la version anterior','23514:tg_enlace_consumo_unico',$q$UPDATE enlace_confirmacion SET respuesta='Rechazar',fecha_respuesta=now() WHERE token_hash='f'$q$);

-- 6. Historial
SELECT pg_temp.probar('evento de paciente sin usuario, JSON > 500 caracteres','OK',format('INSERT INTO historial_cita(id_cita,tipo_evento,estado_anterior,estado_nuevo,tipo_actor,version_cita,valores_nuevos) VALUES (%s,''Rechazo'',''Programada'',''Cancelada'',''Paciente'',1,jsonb_build_object(''motivo'',repeat(''x'',2000)))',current_setting('t.c2')));
SELECT pg_temp.probar('actor Usuario sin id_usuario','23514:ck_historial_actor_usuario',format('INSERT INTO historial_cita(id_cita,tipo_evento,tipo_actor,version_cita) VALUES (%s,''Creacion'',''Usuario'',1)',current_setting('t.c2')));
SELECT pg_temp.probar('eventos de afectacion y reenvio','OK',format($q$INSERT INTO historial_cita(id_cita,id_usuario,tipo_evento,estado_anterior,estado_nuevo,tipo_actor,version_cita) SELECT %s,1,e,'Programada','Programada','Usuario',1 FROM unnest(ARRAY['Afectacion','Reenvio']) e$q$,current_setting('t.c1')));
SELECT pg_temp.probar('evento fuera de catalogo','23514:ck_historial_tipo_evento',format('INSERT INTO historial_cita(id_cita,tipo_evento,tipo_actor,version_cita) VALUES (%s,''Otro'',''Sistema'',1)',current_setting('t.c1')));
SELECT pg_temp.probar('historial: UPDATE','23001','UPDATE historial_cita SET version_cita=2');
SELECT pg_temp.probar('historial: DELETE','23001','DELETE FROM historial_cita');
SELECT pg_temp.probar('historial: TRUNCATE','23001','TRUNCATE historial_cita');
SELECT pg_temp.probar('borrar cita con dependientes','23001',format('DELETE FROM cita WHERE id_cita=%s',current_setting('t.c2')));

-- 7. Alertas (intento fallido de la cita 1; feriado que afecta al medico 1 a las 11h)
INSERT INTO intento_envio(id_notificacion,resultado) SELECT id_notificacion,'Fallido' FROM notificacion WHERE id_cita=current_setting('t.c1')::int AND tipo='Inicial';
SELECT pg_temp.probar('intento exitoso sin destino','23514:ck_intento_destino',$q$INSERT INTO intento_envio(id_notificacion,resultado) SELECT min(id_notificacion),'Exitoso' FROM notificacion$q$);
INSERT INTO bloqueo(tipo,fecha_hora_inicio,fecha_hora_fin,motivo) VALUES ('Feriado',pg_temp.h('11:00'),pg_temp.h('11:30'),'x');
DO $d$ BEGIN PERFORM set_config('t.b',(SELECT max(id_bloqueo)::text FROM bloqueo),false); END $d$;
DO $d$ BEGIN PERFORM set_config('t.i',(SELECT max(id_intento)::text FROM intento_envio),false); END $d$;
SELECT pg_temp.probar('alerta de bloqueo','OK',format('INSERT INTO alerta(id_cita,id_bloqueo,tipo) VALUES (%s,%s,''CitaAfectada'')',current_setting('t.c1'),current_setting('t.b')));
SELECT pg_temp.probar('alerta de envio','OK',format('INSERT INTO alerta(id_cita,id_intento,tipo) VALUES (%s,%s,''SinCorreo'')',current_setting('t.c1'),current_setting('t.i')));
SELECT pg_temp.probar('tipo que no corresponde al origen','23514:ck_alerta_origen',format('INSERT INTO alerta(id_cita,id_intento,tipo) VALUES (%s,%s,''CitaAfectada'')',current_setting('t.c1'),current_setting('t.i')));
SELECT pg_temp.probar('alerta sin origen','23514:ck_alerta_origen',format('INSERT INTO alerta(id_cita,tipo) VALUES (%s,''FalloEnvio'')',current_setting('t.c1')));
SELECT pg_temp.probar('intento de otra cita','23514:tg_alerta_validar',format('INSERT INTO alerta(id_cita,id_intento,tipo) VALUES (%s,%s,''FalloEnvio'')',current_setting('t.c2'),current_setting('t.i')));
SELECT pg_temp.probar('bloqueo que no afecta a la cita','23514:tg_alerta_validar',format('INSERT INTO alerta(id_cita,id_bloqueo,tipo) VALUES (%s,%s,''CitaAfectada'')',current_setting('t.c2'),current_setting('t.b')));
SELECT pg_temp.probar('reprogramar cita afectada y resolver alerta (UPDATE completo, como JPA)','OK',format($q$UPDATE cita SET fecha_hora_inicio=%L,fecha_hora_fin=%L,version=3 WHERE id_cita=%s; UPDATE alerta SET id_cita=id_cita,id_bloqueo=id_bloqueo,id_intento=id_intento,estado='Resuelta',fecha_resolucion=now() WHERE id_cita=%s$q$,pg_temp.h('10:30'),pg_temp.h('11:00'),current_setting('t.c1'),current_setting('t.c1')));

-- 8. Transiciones de estado (A11)
SELECT pg_temp.probar('cita que nace Confirmada','23514:tg_cita_validar_estado',replace(replace(pg_temp.cita(1,'08:00','08:30'),'motivo_codigo)','motivo_codigo,estado)'),'''M1'')','''M1'',''Confirmada'')'));
SELECT pg_temp.probar('cita nueva para transiciones','OK',pg_temp.cita(2,'08:00','08:30',NULL,2));
CREATE FUNCTION pg_temp.estado(e text, extra text DEFAULT '') RETURNS text LANGUAGE sql AS
$$ SELECT format('UPDATE cita SET estado=%L%s WHERE id_medico=2 AND id_paciente=2',e,extra) $$;
SELECT pg_temp.probar('Programada a Confirmada','OK',pg_temp.estado('Confirmada'));
SELECT pg_temp.probar('Confirmada a Programada sin reprogramar','23514:tg_cita_validar_estado',pg_temp.estado('Programada'));
SELECT pg_temp.probar('Confirmada a Programada reprogramando','OK',pg_temp.estado('Programada',format(',version=2,fecha_hora_inicio=%L,fecha_hora_fin=%L',pg_temp.h('10:00'),pg_temp.h('10:30'))));
SELECT pg_temp.probar('Programada a Atendida','OK',pg_temp.estado('Atendida'));
SELECT pg_temp.probar('Atendida a Cancelada','23514:tg_cita_validar_estado',pg_temp.estado('Cancelada',',motivo_cancelacion=''x'''));
SELECT pg_temp.probar('Atendida a No asistio','23514:tg_cita_validar_estado',pg_temp.estado('No asistio'));
SELECT pg_temp.probar('reprogramar cita Atendida','23514:tg_cita_validar_estado',pg_temp.estado('Programada',format(',version=3,fecha_hora_inicio=%L,fecha_hora_fin=%L',pg_temp.h('09:30'),pg_temp.h('10:00'))));

-- 9. Catalogo: toda FK tiene un indice que empieza por sus columnas
SELECT pg_temp.igual('FK sin indice de apoyo','0',(SELECT count(*)::text FROM pg_constraint c WHERE contype='f' AND connamespace='nexora'::regnamespace
  AND NOT EXISTS (SELECT 1 FROM pg_index i WHERE i.indrelid=c.conrelid AND i.indpred IS NULL
    AND (SELECT array_agg(k ORDER BY k) FROM unnest((i.indkey::int2[])[0:cardinality(c.conkey)-1]) k)=(SELECT array_agg(k ORDER BY k) FROM unnest(c.conkey) k))));

-- 10. Sobrecupo autorizado fuera de las franjas del medico (decision del grupo: se rechaza)
INSERT INTO solicitud_excepcional(id_solicitud,id_usuario_solicitante,id_usuario_autorizador,id_medico,id_paciente,id_tipo_consulta,fecha_hora_inicio,fecha_hora_fin,justificacion,estado,fecha_decision,motivo_decision)
 VALUES (900,2,1,1,2,1,pg_temp.h('19:00'),pg_temp.h('19:30'),'fuera de horario','Autorizada',now(),'ok');
SELECT pg_temp.probar('sobrecupo autorizado fuera de franja','23514:tg_cita_validar_franja',pg_temp.cita(1,'19:00','19:30',900,2));

SELECT n, prueba, esperado, obtenido, CASE WHEN esperado=obtenido THEN 'PASA' ELSE 'FALLA' END AS r FROM resultado ORDER BY n;
SELECT count(*) AS total, count(*) FILTER (WHERE esperado=obtenido) AS pasan FROM resultado;
-- Una prueba fallida detiene el script con error; la transaccion se revierte igualmente.
DO $d$ DECLARE v_fallas text; BEGIN
  SELECT string_agg(format('%s. %s (esperado %s, obtenido %s)',n,prueba,esperado,obtenido),E'\n' ORDER BY n)
    INTO v_fallas FROM resultado WHERE esperado IS DISTINCT FROM obtenido;
  IF v_fallas IS NOT NULL THEN
    RAISE EXCEPTION E'Pruebas de integridad fallidas:\n%', v_fallas;
  END IF;
END $d$;
ROLLBACK;
