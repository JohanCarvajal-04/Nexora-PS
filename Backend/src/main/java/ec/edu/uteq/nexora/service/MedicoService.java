package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.Especialidad;
import ec.edu.uteq.nexora.repository.EspecialidadRepository;
import ec.edu.uteq.nexora.repository.EstadoMedico;
import ec.edu.uteq.nexora.repository.Medico;
import ec.edu.uteq.nexora.repository.MedicoRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Médicos, especialidades y vínculo con la cuenta (RF-07; A12, SD-13). */
@Service
public class MedicoService {
    private static final Logger LOG = LoggerFactory.getLogger(MedicoService.class);
    private static final Sort POR_NOMBRE = Sort.by("apellidos", "nombres", "id");

    private final MedicoRepository medicos;
    private final EspecialidadRepository especialidades;
    private final UsuarioRepository usuarios;

    public MedicoService(MedicoRepository medicos, EspecialidadRepository especialidades,
                         UsuarioRepository usuarios) {
        this.medicos = medicos;
        this.especialidades = especialidades;
        this.usuarios = usuarios;
    }

    /** Sin estado devuelve todos. */
    @Transactional(readOnly = true)
    public List<Medico> listar(EstadoMedico estado) {
        return estado == null ? medicos.findAll(POR_NOMBRE) : medicos.findByEstado(estado, POR_NOMBRE);
    }

    @Transactional
    public Medico registrar(String nombres, String apellidos, Long idEspecialidad, EstadoMedico estado,
                            Long idQuienRegistra) {
        Medico medico = medicos.save(
                new Medico(nombres.strip(), apellidos.strip(), buscarEspecialidad(idEspecialidad), estado));
        LOG.info("Médico {} registrado por {}.", medico.getId(), idQuienRegistra);
        return medico;
    }

    /** Cambia solo los datos que llegan. */
    @Transactional
    public Medico modificar(Long id, String nombres, String apellidos, Long idEspecialidad, EstadoMedico estado,
                            Long idQuienModifica) {
        Medico medico = buscar(id);
        if (nombres != null) {
            medico.setNombres(nombres.strip());
        }
        if (apellidos != null) {
            medico.setApellidos(apellidos.strip());
        }
        if (idEspecialidad != null) {
            medico.setEspecialidad(buscarEspecialidad(idEspecialidad));
        }
        if (estado != null) {
            medico.setEstado(estado);
        }
        LOG.info("Médico {} modificado por {}. Estado: {}.", id, idQuienModifica, medico.getEstado());
        return medico;
    }

    @Transactional
    public Medico vincularCuenta(Long id, Long idUsuario, Long idQuienModifica) {
        medicos.bloquear(id);
        Medico medico = buscar(id);
        Usuario cuenta = usuarios.findById(idUsuario)
                .orElseThrow(() -> new NoEncontradoException("La cuenta no existe."));
        if (medico.getUsuario() != null) {
            throw new ConflictoException("El médico ya tiene una cuenta vinculada.");
        }
        if (!cuenta.estaActivo() || !"Médico".equals(cuenta.getRol().getNombre())) {
            throw new ConflictoException("La cuenta debe estar activa y tener el rol Médico.");
        }
        medico.setUsuario(cuenta);
        try {
            medicos.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("Esa cuenta ya está vinculada a otro médico.");
        }
        LOG.info("Cuenta {} vinculada al médico {} por {}.", idUsuario, id, idQuienModifica);
        return medico;
    }

    @Transactional(readOnly = true)
    public List<Especialidad> listarEspecialidades() {
        return especialidades.findAll(Sort.by("nombre"));
    }

    @Transactional
    public Especialidad registrarEspecialidad(String nombre) {
        String limpio = nombre.strip();
        // La base distingue mayúsculas: sin esto entrarían "Pediatría" y "pediatría".
        if (especialidades.existsByNombreIgnoreCase(limpio)) {
            throw new ConflictoException("La especialidad ya existe.");
        }
        try {
            return especialidades.saveAndFlush(new Especialidad(limpio));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("La especialidad ya existe.");
        }
    }

    private Medico buscar(Long id) {
        return medicos.findById(id).orElseThrow(() -> new NoEncontradoException("El médico no existe."));
    }

    private Especialidad buscarEspecialidad(Long id) {
        return especialidades.findById(id)
                .orElseThrow(() -> new DatosNoValidosException("La especialidad no existe."));
    }
}
