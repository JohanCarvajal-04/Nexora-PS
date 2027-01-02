package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.Paciente;
import ec.edu.uteq.nexora.repository.PacienteRepository;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro, búsqueda y datos de contacto de los pacientes (RF-04 a RF-06, RN-11; A12, SD-02). */
@Service
public class PacienteService {
    /** Datos que no cambian después del registro. */
    public record Identidad(String tipo, String numero, String nombres, String apellidos, LocalDate nacimiento) {
    }

    public record ContactoIndicado(String nombre, String telefono, boolean autorizado) {
    }

    /** El correo y el contacto alternativo pueden ir en null. */
    public record DatosContacto(String direccion, String telefono, String correo, ContactoIndicado alternativo) {
    }

    private static final Logger LOG = LoggerFactory.getLogger(PacienteService.class);
    private static final Limit MAXIMO = Limit.of(50);
    private static final LocalDate NACIMIENTO_MINIMO = LocalDate.of(1900, 1, 1);
    private static final String DUPLICADO = "Ya existe un paciente con esa identificación.";

    private final PacienteRepository pacientes;

    public PacienteService(PacienteRepository pacientes) {
        this.pacientes = pacientes;
    }

    /** Devuelve como máximo 50, ordenados por apellido. */
    @Transactional(readOnly = true)
    public List<Paciente> buscar(String criterio) {
        String limpio = criterio.strip();
        String apellidos = sinTildes(limpio);
        if (apellidos.isBlank()) {
            // Solo había tildes sueltas: una búsqueda vacía traería a todos.
            return List.of();
        }
        // Sin esto, "%" y "_" funcionarían como comodines y traerían a todos.
        String literal = apellidos.replaceAll("([\\\\%_])", "\\\\$1");
        return pacientes.buscar(mayusculas(limpio), "%" + literal + "%", MAXIMO);
    }

    @Transactional
    public Paciente registrar(Identidad i, DatosContacto contacto, Long idQuienRegistra) {
        validarIdentidad(i);
        String numero = mayusculas(i.numero());
        if (pacientes.existsByTipoIdentificacionAndNumeroIdentificacion(i.tipo(), numero)) {
            throw new ConflictoException(DUPLICADO);
        }
        Paciente paciente = new Paciente(i.tipo(), numero, i.nombres().strip(), i.apellidos().strip(),
                i.nacimiento());
        aplicar(contacto, paciente);
        try {
            pacientes.saveAndFlush(paciente);
        } catch (DataIntegrityViolationException e) {
            // Otra petición lo registró después de la comprobación.
            throw new ConflictoException(DUPLICADO);
        }
        LOG.info("Paciente {} registrado por {}.", paciente.getId(), idQuienRegistra);
        return paciente;
    }

    /** Sin contacto alternativo en los datos, el que ya estaba registrado no cambia. */
    @Transactional
    public Paciente actualizarContacto(Long id, DatosContacto contacto, Long idQuienModifica) {
        pacientes.bloquear(id);
        Paciente paciente = pacientes.findById(id)
                .orElseThrow(() -> new NoEncontradoException("El paciente no existe."));
        aplicar(contacto, paciente);
        pacientes.saveAndFlush(paciente);
        LOG.info("Contacto del paciente {} actualizado por {}.", id, idQuienModifica);
        return paciente;
    }

    private static void validarIdentidad(Identidad i) {
        if ("Cedula".equals(i.tipo()) && !i.numero().matches("[0-9]{10}")) {
            throw new DatosNoValidosException("La cédula debe tener diez dígitos.");
        }
        if (i.nacimiento().isAfter(LocalDate.now(DisponibilidadService.ZONA))) {
            throw new DatosNoValidosException("La fecha de nacimiento no puede ser futura.");
        }
        if (i.nacimiento().isBefore(NACIMIENTO_MINIMO)) {
            throw new DatosNoValidosException("Revisa el año de nacimiento.");
        }
    }

    private static void aplicar(DatosContacto d, Paciente paciente) {
        ContactoIndicado alternativo = d.alternativo();
        if (alternativo != null && !alternativo.autorizado()) {
            throw new DatosNoValidosException("Falta la autorización para usar el contacto alternativo.");
        }
        paciente.setDireccion(d.direccion().strip());
        paciente.setTelefono(d.telefono());
        paciente.setCorreo(d.correo());
        if (alternativo != null) {
            paciente.autorizarContacto(alternativo.nombre().strip(), alternativo.telefono());
        }
    }

    /** "García" pasa a "garcia"; PacienteRepository hace lo mismo con los apellidos guardados. */
    private static String sinTildes(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static String mayusculas(String numero) {
        return numero.toUpperCase(Locale.ROOT);
    }
}
