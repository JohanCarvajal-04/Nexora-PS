package ec.edu.uteq.nexora.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Lo que ocupa la agenda de un médico: citas activas, también los sobrecupos, y bloqueos (RF-10). */
public interface OcupacionRepository extends Repository<Medico, Long> {
    interface Ocupacion {
        Instant getInicio();

        Instant getFin();
    }

    @Query(value = """
            select fecha_hora_inicio as inicio, fecha_hora_fin as fin from nexora.cita
            where id_medico = :idMedico and estado in ('Programada', 'Confirmada')
              and fecha_hora_inicio < :hasta and fecha_hora_fin > :desde
            union all
            select fecha_hora_inicio, fecha_hora_fin from nexora.bloqueo
            where (id_medico is null or id_medico = :idMedico)
              and fecha_hora_inicio < :hasta and fecha_hora_fin > :desde
            order by inicio""", nativeQuery = true)
    List<Ocupacion> buscar(Long idMedico, Instant desde, Instant hasta);
}
