package ec.edu.uteq.nexora.negocio;

import ec.edu.uteq.nexora.datos.EstadoSesion;
import ec.edu.uteq.nexora.datos.Sesion;
import ec.edu.uteq.nexora.datos.SesionRepository;
import ec.edu.uteq.nexora.datos.Usuario;
import ec.edu.uteq.nexora.datos.UsuarioRepository;
import ec.edu.uteq.nexora.seguridad.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inicio, validación y cierre de sesión del personal (A12, SD-01). */
@Service
public class IdentidadService {
    private final UsuarioRepository usuarios;
    private final SesionRepository sesiones;
    private final PasswordEncoder codificador;
    private final JwtService jwt;
    private final Duration duracion;
    private final Duration inactividad;
    private final String credencialFicticia;

    public IdentidadService(UsuarioRepository usuarios, SesionRepository sesiones,
                            PasswordEncoder codificador, JwtService jwt,
                            @Value("${nexora.sesion.duracion}") Duration duracion,
                            @Value("${nexora.sesion.inactividad}") Duration inactividad) {
        this.usuarios = usuarios;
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

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
