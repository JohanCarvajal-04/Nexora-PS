package ec.edu.uteq.nexora.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @EntityGraph(attributePaths = "rol")
    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    @Override
    @EntityGraph(attributePaths = "rol")
    Optional<Usuario> findById(Long id);

    @EntityGraph(attributePaths = "rol")
    List<Usuario> findAllByOrderByNombreUsuario();
}
