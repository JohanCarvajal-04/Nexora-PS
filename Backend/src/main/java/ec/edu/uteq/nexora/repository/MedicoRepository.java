package ec.edu.uteq.nexora.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MedicoRepository extends JpaRepository<Medico, Long> {
    @Override
    @EntityGraph(attributePaths = {"especialidad", "usuario"})
    Optional<Medico> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"especialidad", "usuario"})
    List<Medico> findAll(Sort orden);

    @EntityGraph(attributePaths = {"especialidad", "usuario"})
    List<Medico> findByEstado(EstadoMedico estado, Sort orden);

    boolean existsByIdAndUsuarioId(Long id, Long idUsuario);

    /** Hace esperar a otra transacción que cambie el mismo médico (A12, SD-13). */
    @Query(value = "select id_medico from nexora.medico where id_medico = :id for no key update", nativeQuery = true)
    Optional<Long> bloquear(Long id);
}
