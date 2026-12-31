package ec.edu.uteq.nexora.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DuracionConsultaRepository extends JpaRepository<DuracionConsulta, Long> {
    /** Un tipo de consulta con los minutos del médico, o null si no los tiene definidos. */
    record DuracionPorTipo(Long idTipo, String tipo, Integer minutos) {
    }

    @Query("""
            select new ec.edu.uteq.nexora.repository.DuracionConsultaRepository$DuracionPorTipo(
                t.id, t.nombre, d.duracionMinutos)
            from TipoConsulta t left join DuracionConsulta d on d.tipoConsulta = t and d.medico.id = :idMedico
            order by t.id""")
    List<DuracionPorTipo> listarPorMedico(Long idMedico);

    /** Crea la duración o cambia la que existe, en una sola orden (A12, SD-13). */
    @Modifying
    @Query(value = """
            insert into nexora.duracion_consulta (id_medico, id_tipo_consulta, duracion_minutos)
            values (:idMedico, :idTipo, :minutos)
            on conflict (id_medico, id_tipo_consulta) do update set duracion_minutos = excluded.duracion_minutos""",
            nativeQuery = true)
    void guardar(Long idMedico, Long idTipo, int minutos);
}
