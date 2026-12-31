package ec.edu.uteq.nexora.service;

import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.RolRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea el primer administrador con la clave del .env, solo si todavía no hay cuentas. */
@Component
class PrimerAdministrador implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder codificador;
    private final String usuario;
    private final String clave;

    PrimerAdministrador(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder codificador,
                        @Value("${nexora.admin.usuario}") String usuario,
                        @Value("${nexora.admin.clave}") String clave) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.codificador = codificador;
        this.usuario = usuario;
        this.clave = clave;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (clave.isBlank() || usuarios.count() > 0) {
            return;
        }
        usuarios.save(new Usuario(usuario, codificador.encode(clave),
                roles.findByNombre("Administrador").orElseThrow(), EstadoUsuario.ACTIVO));
    }
}
