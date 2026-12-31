package ec.edu.uteq.nexora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Se excluye el usuario que Spring crea por defecto: las cuentas están en la base. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class NexoraApplication {
    public static void main(String[] args) {
        SpringApplication.run(NexoraApplication.class, args);
    }
}
