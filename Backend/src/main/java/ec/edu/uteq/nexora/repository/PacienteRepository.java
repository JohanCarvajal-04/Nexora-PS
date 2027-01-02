package ec.edu.uteq.nexora.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {
    @Override
    @EntityGraph(attributePaths = "contacto")
    Optional<Paciente> findById(Long id);

    boolean existsByTipoIdentificacionAndNumeroIdentificacion(String tipo, String numero);

    /** El número debe ser exacto; los apellidos pueden ir incompletos y sin tildes (A12, SD-02). */
    @EntityGraph(attributePaths = "contacto")
    @Query("""
            select p from Paciente p
            where p.numeroIdentificacion = :numero
                or cast(function('translate', lower(p.apellidos), 'áéíóúüñ', 'aeiouun') as string)
                    like :apellidos escape '\\'
            order by p.apellidos, p.nombres, p.id""")
    List<Paciente> buscar(String numero, String apellidos, Limit limite);

    /** Hace esperar a otra transacción que cambie el mismo paciente. */
    @Query(value = "select id_paciente from nexora.paciente where id_paciente = :id for no key update",
            nativeQuery = true)
    Optional<Long> bloquear(Long id);
}
