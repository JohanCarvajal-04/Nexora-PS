package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.Bloqueo;
import ec.edu.uteq.nexora.repository.BloqueoRepository;
import ec.edu.uteq.nexora.repository.CitaAfectadaRepository.CitaAfectada;
import ec.edu.uteq.nexora.repository.DuracionConsultaRepository;
import ec.edu.uteq.nexora.repository.DuracionConsultaRepository.DuracionPorTipo;
import ec.edu.uteq.nexora.repository.EstadoHorario;
import ec.edu.uteq.nexora.repository.HorarioAtencion;
import ec.edu.uteq.nexora.repository.HorarioAtencionRepository;
import ec.edu.uteq.nexora.repository.Medico;
import ec.edu.uteq.nexora.repository.MedicoRepository;
import ec.edu.uteq.nexora.repository.TipoBloqueo;
import ec.edu.uteq.nexora.repository.TipoConsulta;
import ec.edu.uteq.nexora.repository.TipoConsultaRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Franjas, duraciones y bloqueos (RF-08, RF-09; A12, SD-13 y SD-03). */
@Service
public class HorarioService {
    private static final Logger LOG = LoggerFactory.getLogger(HorarioService.class);

    /** Cita afectada, en hora local. */
    public record CitaBloqueada(Long id, String medico, LocalDateTime inicio, LocalDateTime fin) {
        static CitaBloqueada de(CitaAfectada c) {
            return new CitaBloqueada(c.getIdCita(), c.getMedico(), local(c.getInicio()), local(c.getFin()));
        }
    }

    /** Un bloqueo en hora local y las citas que todavía afecta. */
    public record DetalleBloqueo(Bloqueo bloqueo, LocalDateTime inicio, LocalDateTime fin,
                                 List<CitaBloqueada> citas) {
        static DetalleBloqueo de(Bloqueo b, List<CitaAfectada> citas) {
            return new DetalleBloqueo(b, local(b.getFechaHoraInicio()), local(b.getFechaHoraFin()),
                    citas.stream().map(CitaBloqueada::de).toList());
        }
    }

    private final HorarioAtencionRepository horarios;
    private final DuracionConsultaRepository duraciones;
    private final TipoConsultaRepository tipos;
    private final MedicoRepository medicos;
    private final BloqueoRepository bloqueos;
    private final CitasAfectadasService citasAfectadas;

    public HorarioService(HorarioAtencionRepository horarios, DuracionConsultaRepository duraciones,
                          TipoConsultaRepository tipos, MedicoRepository medicos, BloqueoRepository bloqueos,
                          CitasAfectadasService citasAfectadas) {
        this.horarios = horarios;
        this.duraciones = duraciones;
        this.tipos = tipos;
        this.medicos = medicos;
        this.bloqueos = bloqueos;
        this.citasAfectadas = citasAfectadas;
    }

    /** Todas las franjas, también las inactivas. */
    @Transactional(readOnly = true)
    public List<HorarioAtencion> listarFranjas(Long idMedico) {
        exigirMedico(idMedico);
        return horarios.findByMedicoIdOrderByDiaSemanaAscHoraInicioAsc(idMedico);
    }

    @Transactional
    public HorarioAtencion agregarFranja(Long idMedico, int dia, LocalTime inicio, LocalTime fin,
                                         Long idQuienModifica) {
        exigirMedico(idMedico);
        HorarioAtencion franja = guardar(
                new HorarioAtencion(medicos.getReferenceById(idMedico), dia, inicio, fin));
        LOG.info("Franja {} del médico {} agregada por {}.", franja.getId(), idMedico, idQuienModifica);
        return franja;
    }

    /** Cambia solo los datos que llegan. Una franja no se borra: se desactiva. */
    @Transactional
    public HorarioAtencion modificarFranja(Long idMedico, Long id, Integer dia, LocalTime inicio, LocalTime fin,
                                           EstadoHorario estado, Long idQuienModifica) {
        HorarioAtencion franja = horarios.findByIdAndMedicoId(id, idMedico)
                .orElseThrow(() -> new NoEncontradoException("La franja no existe."));
        if (dia != null) {
            franja.setDiaSemana(dia);
        }
        if (inicio != null) {
            franja.setHoraInicio(inicio);
        }
        if (fin != null) {
            franja.setHoraFin(fin);
        }
        if (estado != null) {
            franja.setEstado(estado);
        }
        guardar(franja);
        LOG.info("Franja {} del médico {} modificada por {}. Estado: {}.", id, idMedico, idQuienModifica,
                franja.getEstado());
        return franja;
    }

    /** Todos los tipos de consulta; los minutos van en null si faltan. */
    @Transactional(readOnly = true)
    public List<DuracionPorTipo> listarDuraciones(Long idMedico) {
        exigirMedico(idMedico);
        return duraciones.listarPorMedico(idMedico);
    }

    @Transactional
    public DuracionPorTipo definirDuracion(Long idMedico, Long idTipo, int minutos, Long idQuienModifica) {
        exigirMedico(idMedico);
        TipoConsulta tipo = tipos.findById(idTipo)
                .orElseThrow(() -> new NoEncontradoException("El tipo de consulta no existe."));
        duraciones.guardar(idMedico, idTipo, minutos);
        LOG.info("Duración del médico {} para el tipo {} definida en {} min por {}.", idMedico, idTipo, minutos,
                idQuienModifica);
        return new DuracionPorTipo(idTipo, tipo.getNombre(), minutos);
    }

    /** Los vigentes y futuros, o los que ya terminaron. */
    @Transactional(readOnly = true)
    public List<DetalleBloqueo> listarBloqueos(boolean pasados) {
        Instant ahora = Instant.now();
        List<Bloqueo> lista = pasados
                ? bloqueos.findByFechaHoraFinLessThanEqualOrderByFechaHoraInicioDescIdDesc(ahora)
                : bloqueos.findByFechaHoraFinAfterOrderByFechaHoraInicioAscIdAsc(ahora);
        Map<Long, List<CitaAfectada>> citas = citasAfectadas.pendientes(lista.stream().map(Bloqueo::getId).toList());
        return lista.stream().map(b -> DetalleBloqueo.de(b, citas.getOrDefault(b.getId(), List.of()))).toList();
    }

    @Transactional
    public DetalleBloqueo registrarBloqueo(TipoBloqueo tipo, Long idMedico, LocalDateTime inicio, LocalDateTime fin,
                                           String motivo, Long idQuienRegistra) {
        if ((tipo == TipoBloqueo.AUSENCIA) != (idMedico != null)) {
            throw new DatosNoValidosException(idMedico == null ? "La ausencia necesita un médico."
                    : "El feriado y el cierre son para todos: no llevan médico.");
        }
        Medico medico = idMedico == null ? null : medicos.findById(idMedico)
                .orElseThrow(() -> new DatosNoValidosException("El médico no existe."));
        Bloqueo bloqueo = new Bloqueo(tipo, medico, instante(inicio), instante(fin), motivo.strip());
        if (!bloqueo.getFechaHoraFin().isAfter(Instant.now())) {
            throw new DatosNoValidosException("El periodo ya terminó.");
        }
        return guardar(bloqueo, idQuienRegistra);
    }

    /** Cambia solo los datos que llegan. El tipo y el médico no se cambian. */
    @Transactional
    public DetalleBloqueo corregirBloqueo(Long id, LocalDateTime inicio, LocalDateTime fin, String motivo,
                                          Long idQuienCorrige) {
        bloqueos.bloquear(id);
        Bloqueo bloqueo = bloqueos.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El bloqueo no existe."));
        if (inicio != null) {
            bloqueo.setFechaHoraInicio(instante(inicio));
        }
        if (fin != null) {
            bloqueo.setFechaHoraFin(instante(fin));
        }
        if (motivo != null) {
            bloqueo.setMotivo(motivo.strip());
        }
        return guardar(bloqueo, idQuienCorrige);
    }

    /** Al guardar, la base hace esperar a las citas de esos médicos: ninguna queda sin revisar (SD-03). */
    private DetalleBloqueo guardar(Bloqueo bloqueo, Long idUsuario) {
        if (!bloqueo.getFechaHoraInicio().isBefore(bloqueo.getFechaHoraFin())) {
            throw new DatosNoValidosException("El final debe ser posterior al inicio.");
        }
        bloqueos.saveAndFlush(bloqueo);
        List<CitaAfectada> citas = citasAfectadas.actualizar(bloqueo.getId(), idUsuario);
        LOG.info("Bloqueo {} guardado por {}. Citas afectadas: {}.", bloqueo.getId(), idUsuario, citas.size());
        return DetalleBloqueo.de(bloqueo, citas);
    }

    private static Instant instante(LocalDateTime hora) {
        return hora.atZone(DisponibilidadService.ZONA).toInstant();
    }

    private static LocalDateTime local(Instant momento) {
        return LocalDateTime.ofInstant(momento, DisponibilidadService.ZONA);
    }

    /** La base rechaza la superposición aunque dos administradores guarden a la vez. */
    private HorarioAtencion guardar(HorarioAtencion franja) {
        if (!franja.getHoraInicio().isBefore(franja.getHoraFin())) {
            throw new DatosNoValidosException("La hora final debe ser posterior a la inicial.");
        }
        try {
            return horarios.saveAndFlush(franja);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("La franja se cruza con otra del mismo día.");
        }
    }

    private void exigirMedico(Long id) {
        if (!medicos.existsById(id)) {
            throw new NoEncontradoException("El médico no existe.");
        }
    }
}
