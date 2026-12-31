package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.CitaAfectadaRepository;
import ec.edu.uteq.nexora.repository.CitaAfectadaRepository.CitaAfectada;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Citas que un bloqueo deja sin atención (RF-20, RN-08; A12, SD-03). No las cancela ni las mueve. */
@Service
public class CitasAfectadasService {
    private final CitaAfectadaRepository afectadas;

    public CitasAfectadasService(CitaAfectadaRepository afectadas) {
        this.afectadas = afectadas;
    }

    /** En la misma transacción que guarda el bloqueo: se registran los dos o ninguno. */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<CitaAfectada> actualizar(Long idBloqueo, Long idUsuario) {
        afectadas.resolverLibres(idBloqueo);
        afectadas.alertar(idBloqueo, idUsuario);
        return afectadas.pendientes(List.of(idBloqueo));
    }

    @Transactional(readOnly = true)
    public Map<Long, List<CitaAfectada>> pendientes(Collection<Long> idsBloqueo) {
        return idsBloqueo.isEmpty() ? Map.of()
                : afectadas.pendientes(idsBloqueo).stream().collect(Collectors.groupingBy(CitaAfectada::getIdBloqueo));
    }
}
