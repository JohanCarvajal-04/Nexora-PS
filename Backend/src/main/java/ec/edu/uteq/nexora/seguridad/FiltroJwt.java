package ec.edu.uteq.nexora.seguridad;

import ec.edu.uteq.nexora.negocio.IdentidadService;
import ec.edu.uteq.nexora.negocio.SesionNoValidaException;
import ec.edu.uteq.nexora.negocio.UsuarioAutenticado;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Revisa el JWT y la sesión de cada petición. Si algo falla, responde 401 y la petición termina. */
class FiltroJwt extends OncePerRequestFilter {
    private static final String BEARER = "Bearer ";

    private final JwtService jwt;
    private final IdentidadService identidad;

    FiltroJwt(JwtService jwt, IdentidadService identidad) {
        this.jwt = jwt;
        this.identidad = identidad;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return peticion.getRequestURI().equals(SecurityConfig.LOGIN);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String cabecera = peticion.getHeader("Authorization");
        if (cabecera != null && cabecera.startsWith(BEARER)) {
            String token = cabecera.substring(BEARER.length());
            try {
                jwt.verificar(token);
                UsuarioAutenticado usuario = identidad.validarSesion(token);
                SecurityContextHolder.getContext().setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(usuario, null,
                                List.of(new SimpleGrantedAuthority(autoridad(usuario.rol())))));
            } catch (JwtException | IllegalArgumentException e) {
                SecurityConfig.responder(respuesta, 401, "La sesión no es válida.");
                return;
            } catch (SesionNoValidaException e) {
                SecurityConfig.responder(respuesta, 401, e.getMessage());
                return;
            }
        }
        cadena.doFilter(peticion, respuesta);
    }

    /** "Médico" pasa a ROLE_MEDICO, para usar hasRole("MEDICO"). */
    static String autoridad(String rol) {
        return "ROLE_" + Normalizer.normalize(rol, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
    }
}
