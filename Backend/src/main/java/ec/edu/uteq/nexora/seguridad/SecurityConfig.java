package ec.edu.uteq.nexora.seguridad;

import ec.edu.uteq.nexora.negocio.IdentidadService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Todo exige sesión salvo el inicio de sesión. Los permisos por rol de cada módulo van en su
 * controlador con @PreAuthorize("hasRole('RECEPCIONISTA')") (RF-02).
 */
@Configuration
@EnableMethodSecurity
class SecurityConfig {
    static final String LOGIN = "/api/auth/login";

    @Bean
    SecurityFilterChain cadena(HttpSecurity http, JwtService jwt, IdentidadService identidad) throws Exception {
        return http
                // Sin cookies: el token viaja en una cabecera, así que no aplica CSRF.
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, LOGIN).permitAll()
                        .requestMatchers("/api/usuarios/**").hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((q, r, x) -> responder(r, 401, "Debe iniciar sesión."))
                        .accessDeniedHandler((q, r, x) -> responder(r, 403, "No tiene permiso para esta acción.")))
                .addFilterBefore(new FiltroJwt(jwt, identidad), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /** Mismo formato de error que usan los controladores (ProblemDetail). */
    static void responder(HttpServletResponse respuesta, int estado, String detalle) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        respuesta.getWriter().write("{\"status\":%d,\"detail\":\"%s\"}".formatted(estado, detalle));
    }
}
