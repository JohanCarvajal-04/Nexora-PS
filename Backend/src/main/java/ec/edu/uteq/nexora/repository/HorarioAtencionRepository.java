package ec.edu.uteq.nexora.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HorarioAtencionRepository extends JpaRepository<HorarioAtencion, Long> {
    List<HorarioAtencion> findByMedicoIdOrderByDiaSemanaAscHoraInicioAsc(Long idMedico);

    List<HorarioAtencion> findByMedicoIdAndDiaSemanaAndEstadoOrderByHoraInicio(Long idMedico, int diaSemana,
                                                                               EstadoHorario estado);

    Optional<HorarioAtencion> findByIdAndMedicoId(Long id, Long idMedico);
}
