package ec.edu.uteq.nexora.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * Los cambios exigen que la sesión siga activa en la base: así una petición que llega
 * a la vez que el cierre no puede volver a abrirla.
 */
public interface SesionRepository extends JpaRepository<Sesion, Long> {
    @Query("select s from Sesion s join fetch s.usuario u join fetch u.rol where s.tokenHash = :hash")
    Optional<Sesion> findSesionConUsuario(String hash);

    @Modifying
    @Query("update Sesion s set s.fechaUltimoUso = :ahora where s.id = :id and s.estado = EstadoSesion.ACTIVA")
    int registrarUso(Long id, Instant ahora);

    @Modifying
    @Query("update Sesion s set s.estado = :estado where s.id = :id and s.estado = EstadoSesion.ACTIVA")
    int terminar(Long id, EstadoSesion estado);

    @Modifying(flushAutomatically = true)
    @Query("update Sesion s set s.estado = EstadoSesion.REVOCADA, s.fechaRevocacion = :ahora, "
            + "s.motivoRevocacion = :motivo where s.usuario.id = :idUsuario and s.estado = EstadoSesion.ACTIVA")
    int revocarDeUsuario(Long idUsuario, String motivo, Instant ahora);
}
