package ec.edu.uteq.nexora.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Alertas de las citas que un bloqueo deja sin atención (RF-20, RN-08). Nunca cambia las citas. */
public interface CitaAfectadaRepository extends Repository<Bloqueo, Long> {
    interface CitaAfectada {
        Long getIdBloqueo();

        Long getIdCita();

        String getMedico();

        Instant getInicio();

        Instant getFin();
    }

    /** Crea la alerta y el evento de cada cita activa que cruza el bloqueo y todavía no los tiene. */
    @Modifying
    @Query(value = """
            with nuevas as (
                insert into nexora.alerta (id_cita, id_bloqueo, tipo)
                select c.id_cita, b.id_bloqueo, 'CitaAfectada'
                from nexora.bloqueo b join nexora.cita c
                  on (b.id_medico is null or b.id_medico = c.id_medico)
                 and c.fecha_hora_inicio < b.fecha_hora_fin and c.fecha_hora_fin > b.fecha_hora_inicio
                where b.id_bloqueo = :idBloqueo and c.estado in ('Programada', 'Confirmada')
                  and not exists (select 1 from nexora.alerta a where a.id_cita = c.id_cita
                                  and a.id_bloqueo = b.id_bloqueo and a.estado = 'Pendiente')
                returning id_cita)
            insert into nexora.historial_cita (id_usuario, id_cita, tipo_evento, estado_anterior, estado_nuevo,
                                               tipo_actor, version_cita)
            select :idUsuario, c.id_cita, 'Afectacion', c.estado, c.estado, 'Usuario', c.version
            from nuevas join nexora.cita c using (id_cita)""", nativeQuery = true)
    int alertar(Long idBloqueo, Long idUsuario);

    /** Resuelve las alertas pendientes de las citas que el bloqueo corregido ya no cruza. */
    @Modifying
    @Query(value = """
            update nexora.alerta a set estado = 'Resuelta', fecha_resolucion = now()
            from nexora.bloqueo b, nexora.cita c
            where a.id_bloqueo = :idBloqueo and a.estado = 'Pendiente'
              and b.id_bloqueo = a.id_bloqueo and c.id_cita = a.id_cita
              and (c.fecha_hora_inicio >= b.fecha_hora_fin or c.fecha_hora_fin <= b.fecha_hora_inicio)""",
            nativeQuery = true)
    int resolverLibres(Long idBloqueo);

    @Query(value = """
            select a.id_bloqueo as "idBloqueo", c.id_cita as "idCita", m.nombres || ' ' || m.apellidos as "medico",
                   c.fecha_hora_inicio as "inicio", c.fecha_hora_fin as "fin"
            from nexora.alerta a join nexora.cita c using (id_cita) join nexora.medico m using (id_medico)
            where a.id_bloqueo in (:idsBloqueo) and a.estado = 'Pendiente'
            order by c.fecha_hora_inicio, c.id_cita""", nativeQuery = true)
    List<CitaAfectada> pendientes(Collection<Long> idsBloqueo);
}
