package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.EstadoSesion;
import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.Rol;
import ec.edu.uteq.nexora.repository.RolRepository;
import ec.edu.uteq.nexora.repository.Sesion;
import ec.edu.uteq.nexora.repository.SesionRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import ec.edu.uteq.nexora.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sesiones (A12, SD-01) y cuentas del personal (A12, SD-15). */
@Service
public class IdentidadService {
    private static final Logger LOG = LoggerFactory.getLogger(IdentidadService.class);

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final SesionRepository sesiones;
    private final PasswordEncoder codificador;
    private final JwtService jwt;
    private final Duration duracion;
    private final Duration inactividad;
    private final String credencialFicticia;

    public IdentidadService(UsuarioRepository usuarios, RolRepository roles, SesionRepository sesiones,
                            PasswordEncoder codificador, JwtService jwt,
                            @Value("${nexora.sesion.duracion}") Duration duracion,
                            @Value("${nexora.sesion.inactividad}") Duration inactividad) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.sesiones = sesiones;
        this.codificador = codificador;
        this.jwt = jwt;
        this.duracion = duracion;
        this.inactividad = inactividad;
        this.credencialFicticia = codificador.encode("sin cuenta");
    }

    @Transactional
    public SesionIniciada autenticar(String nombreUsuario, String clave, String ip, String agente) {
        Usuario usuario = usuarios.findByNombreUsuario(nombreUsuario).orElse(null);
        // Se compara aunque la cuenta no exista, para que el tiempo de respuesta no la delate.
        boolean coincide = codificador.matches(clave,
                usuario == null ? credencialFicticia : usuario.getCredencialDerivada());
        if (usuario == null || !coincide || !usuario.estaActivo()) {
            LOG.warn("Inicio de sesión rechazado.");
            throw new CredencialesNoValidasException();
        }
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiracion = ahora.plus(duracion);
        String token = jwt.firmar(usuario.getId(), ahora, expiracion);
        sesiones.save(new Sesion(usuario, hash(token), ahora, expiracion, ip, agente));
        return new SesionIniciada(token, usuario.getRol().getNombre(), expiracion);
    }

    /** El rol y el estado salen de la base en cada petición, no del token. */
    @Transactional(noRollbackFor = SesionNoValidaException.class)
    public UsuarioAutenticado validarSesion(String token) {
        Instant ahora = Instant.now();
        Sesion sesion = sesiones.findSesionConUsuario(hash(token))
                .filter(s -> s.estaVigente(ahora) && s.getUsuario().estaActivo())
                .orElseThrow(() -> new SesionNoValidaException("La sesión no es válida."));
        if (sesion.getFechaUltimoUso().plus(inactividad).isBefore(ahora)) {
            sesiones.terminar(sesion.getId(), EstadoSesion.EXPIRADA);
            throw new SesionNoValidaException("La sesión venció por inactividad.");
        }
        if (sesiones.registrarUso(sesion.getId(), ahora) == 0) {
            throw new SesionNoValidaException("La sesión no es válida.");
        }
        Usuario u = sesion.getUsuario();
        return new UsuarioAutenticado(u.getId(), u.getNombreUsuario(), u.getRol().getNombre(), sesion.getId());
    }

    @Transactional
    public void cerrarSesion(Long idSesion) {
        sesiones.terminar(idSesion, EstadoSesion.CERRADA);
    }

    @Transactional(readOnly = true)
    public List<Rol> listarRoles() {
        return roles.findAll(Sort.by("nombre"));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNombreUsuario();
    }

    @Transactional
    public Usuario registrar(String nombreUsuario, String clave, String rol, EstadoUsuario estado) {
        if (clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new DatosNoValidosException("La contraseña es demasiado larga.");
        }
        Usuario usuario = new Usuario(nombreUsuario, codificador.encode(clave), buscarRol(rol), estado);
        try {
            return usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("El nombre de usuario ya existe.");
        }
    }

    /** Cambia el rol o el estado. Si algo cambió, corta las sesiones abiertas de esa cuenta (RF-03). */
    @Transactional
    public Usuario modificar(Long id, String rol, EstadoUsuario estado, Long idQuienModifica) {
        if (id.equals(idQuienModifica)) {
            // Evita que el sistema se quede sin administrador.
            throw new ConflictoException("No puede cambiar su propia cuenta.");
        }
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new NoEncontradoException("La cuenta no existe."));
        String motivo = null;
        if (rol != null && !rol.equals(usuario.getRol().getNombre())) {
            usuario.setRol(buscarRol(rol));
            motivo = "Cambio de rol";
        }
        if (estado != null && estado != usuario.getEstado()) {
            usuario.setEstado(estado);
            motivo = estado == EstadoUsuario.INACTIVO ? "Cuenta desactivada" : "Cuenta activada";
        }
        if (motivo != null) {
            int cerradas = sesiones.revocarDeUsuario(id, motivo, Instant.now());
            LOG.info("Cuenta {} modificada por {}: {}. Sesiones cerradas: {}.", id, idQuienModifica, motivo, cerradas);
        }
        return usuario;
    }

    private Rol buscarRol(String nombre) {
        return roles.findByNombre(nombre).orElseThrow(() -> new DatosNoValidosException("El rol no existe."));
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
