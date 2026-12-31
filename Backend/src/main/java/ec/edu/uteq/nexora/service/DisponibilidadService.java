package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.DuracionConsultaRepository;
import ec.edu.uteq.nexora.repository.DuracionConsultaRepository.DuracionPorTipo;
import ec.edu.uteq.nexora.repository.EstadoHorario;
import ec.edu.uteq.nexora.repository.EstadoMedico;
import ec.edu.uteq.nexora.repository.HorarioAtencionRepository;
import ec.edu.uteq.nexora.repository.Medico;
import ec.edu.uteq.nexora.repository.MedicoRepository;
import ec.edu.uteq.nexora.repository.OcupacionRepository;
import ec.edu.uteq.nexora.repository.TipoConsulta;
import ec.edu.uteq.nexora.repository.TipoConsultaRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Intervalos ordinarios que se pueden ofrecer para una cita (RF-10, RN-02; A12, SD-04). */
@Service
public class DisponibilidadService {
    /** La misma zona que usa la base para validar las citas. El servidor trabaja en UTC. */
    static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    /** Hora local; el fin no está incluido. */
    public record Intervalo(LocalDateTime inicio, LocalDateTime fin) {
    }

    /** Si no hay intervalos, el motivo dice por qué. Los minutos van en null si no están definidos. */
    public record Disponibilidad(Integer minutos, List<Intervalo> intervalos, String motivo) {
    }

    private final MedicoRepository medicos;
    private final TipoConsultaRepository tipos;
    private final DuracionConsultaRepository duraciones;
    private final HorarioAtencionRepository horarios;
    private final OcupacionRepository ocupaciones;

    public DisponibilidadService(MedicoRepository medicos, TipoConsultaRepository tipos,
                                 DuracionConsultaRepository duraciones, HorarioAtencionRepository horarios,
                                 OcupacionRepository ocupaciones) {
        this.medicos = medicos;
        this.tipos = tipos;
        this.duraciones = duraciones;
        this.horarios = horarios;
        this.ocupaciones = ocupaciones;
    }

    @Transactional(readOnly = true)
    public List<TipoConsulta> listarTipos() {
        return tipos.findAll(Sort.by("id"));
    }

    /** Es informativa y no reserva: al guardar la cita hay que volver a comprobar (SD-04). */
    @Transactional(readOnly = true)
    public Disponibilidad intervalosLibres(Long idMedico, LocalDate fecha, Long idTipo, UsuarioAutenticado quien) {
        if ("Médico".equals(quien.rol()) && !medicos.existsByIdAndUsuarioId(idMedico, quien.idUsuario())) {
            throw new AccessDeniedException("Un médico solo consulta su disponibilidad.");
        }
        Medico medico = medicos.findById(idMedico)
                .orElseThrow(() -> new NoEncontradoException("El médico no existe."));
        DuracionPorTipo duracion = duraciones.listarPorMedico(idMedico).stream()
                .filter(d -> d.idTipo().equals(idTipo)).findFirst()
                .orElseThrow(() -> new NoEncontradoException("El tipo de consulta no existe."));
        Integer minutos = duracion.minutos();
        LocalDateTime ahora = LocalDateTime.now(ZONA);
        if (medico.getEstado() != EstadoMedico.ACTIVO) {
            return sinIntervalos(minutos, "El médico está inactivo.");
        }
        if (minutos == null) {
            return sinIntervalos(null, "El médico no tiene definida la duración de " + duracion.tipo() + ".");
        }
        if (fecha.isBefore(ahora.toLocalDate())) {
            return sinIntervalos(minutos, "La fecha ya pasó.");
        }
        List<Intervalo> franjas = horarios.findByMedicoIdAndDiaSemanaAndEstadoOrderByHoraInicio(idMedico,
                        fecha.getDayOfWeek().getValue(), EstadoHorario.ACTIVO).stream()
                .map(h -> new Intervalo(fecha.atTime(h.getHoraInicio()), fecha.atTime(h.getHoraFin()))).toList();
        if (franjas.isEmpty()) {
            return sinIntervalos(minutos, "El médico no atiende ese día.");
        }
        List<Intervalo> ocupados = ocupaciones.buscar(idMedico, fecha.atStartOfDay(ZONA).toInstant(),
                        fecha.plusDays(1).atStartOfDay(ZONA).toInstant()).stream()
                .map(o -> new Intervalo(LocalDateTime.ofInstant(o.getInicio(), ZONA),
                        LocalDateTime.ofInstant(o.getFin(), ZONA))).toList();
        List<Intervalo> libres = generar(franjas, ocupados, Duration.ofMinutes(minutos), ahora);
        return libres.isEmpty() ? sinIntervalos(minutos, "No quedan intervalos libres ese día.")
                : new Disponibilidad(minutos, libres, null);
    }

    /**
     * Intervalos seguidos desde el inicio de cada hueco. No une franjas contiguas, porque la base exige
     * que la cita quepa en una sola. Los ocupados llegan ordenados por inicio.
     */
    static List<Intervalo> generar(List<Intervalo> franjas, List<Intervalo> ocupados, Duration duracion,
                                   LocalDateTime ahora) {
        List<Intervalo> libres = new ArrayList<>();
        for (Intervalo franja : franjas) {
            LocalDateTime inicio = franja.inicio();
            while (!inicio.plus(duracion).isAfter(franja.fin())) {
                Intervalo propuesto = new Intervalo(inicio, inicio.plus(duracion));
                LocalDateTime finOcupado = finDelCruce(propuesto, ocupados);
                if (finOcupado != null) {
                    inicio = finOcupado;
                    continue;
                }
                if (!inicio.isBefore(ahora)) {
                    libres.add(propuesto);
                }
                inicio = propuesto.fin();
            }
        }
        return libres;
    }

    /** Fin del primer ocupado que se cruza con el intervalo, o null si está libre. */
    private static LocalDateTime finDelCruce(Intervalo i, List<Intervalo> ocupados) {
        return ocupados.stream().filter(o -> o.inicio().isBefore(i.fin()) && o.fin().isAfter(i.inicio()))
                .map(Intervalo::fin).findFirst().orElse(null);
    }

    private static Disponibilidad sinIntervalos(Integer minutos, String motivo) {
        return new Disponibilidad(minutos, List.of(), motivo);
    }
}
