package ec.edu.uteq.nexora.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BloqueoRepository extends JpaRepository<Bloqueo, Long> {
    @Override
    @EntityGraph(attributePaths = "medico")
    Optional<Bloqueo> findById(Long id);

    @EntityGraph(attributePaths = "medico")
    List<Bloqueo> findByFechaHoraFinAfterOrderByFechaHoraInicioAscIdAsc(Instant momento);

    @EntityGraph(attributePaths = "medico")
    List<Bloqueo> findByFechaHoraFinLessThanEqualOrderByFechaHoraInicioDescIdDesc(Instant momento);

    /** Hace esperar a otra transacción que corrija el mismo bloqueo. */
    @Query(value = "select id_bloqueo from nexora.bloqueo where id_bloqueo = :id for no key update",
            nativeQuery = true)
    Optional<Long> bloquear(Long id);
}
