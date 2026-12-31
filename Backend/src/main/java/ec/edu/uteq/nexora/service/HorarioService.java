package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.DuracionConsultaRepository;
import ec.edu.uteq.nexora.repository.DuracionConsultaRepository.DuracionPorTipo;
import ec.edu.uteq.nexora.repository.EstadoHorario;
import ec.edu.uteq.nexora.repository.HorarioAtencion;
import ec.edu.uteq.nexora.repository.HorarioAtencionRepository;
import ec.edu.uteq.nexora.repository.MedicoRepository;
import ec.edu.uteq.nexora.repository.TipoConsulta;
import ec.edu.uteq.nexora.repository.TipoConsultaRepository;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Franjas de atención y duración de las consultas (RF-08; A12, SD-13). */
@Service
public class HorarioService {
    private static final Logger LOG = LoggerFactory.getLogger(HorarioService.class);

    private final HorarioAtencionRepository horarios;
    private final DuracionConsultaRepository duraciones;
    private final TipoConsultaRepository tipos;
    private final MedicoRepository medicos;

    public HorarioService(HorarioAtencionRepository horarios, DuracionConsultaRepository duraciones,
                          TipoConsultaRepository tipos, MedicoRepository medicos) {
        this.horarios = horarios;
        this.duraciones = duraciones;
        this.tipos = tipos;
        this.medicos = medicos;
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
