package ec.edu.uteq.nexora.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Aparte de SecurityConfig para no crear un ciclo con IdentidadService. */
@Configuration
class CodificadorConfig {
    /** bcrypt genera una sal distinta por cuenta (RNF-04). */
    @Bean
    PasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }
}
