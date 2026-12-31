package ec.edu.uteq.nexora.controller;

import ec.edu.uteq.nexora.service.IdentidadService;
import ec.edu.uteq.nexora.service.SesionIniciada;
import ec.edu.uteq.nexora.service.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {
    record Credenciales(@NotBlank @Size(max = 50) String usuario, @NotBlank @Size(max = 72) String clave) {
    }

    record DatosSesion(String usuario, String rol) {
    }

    private final IdentidadService identidad;

    AuthController(IdentidadService identidad) {
        this.identidad = identidad;
    }

    @PostMapping("/login")
    SesionIniciada login(@Valid @RequestBody Credenciales c, HttpServletRequest peticion) {
        String agente = peticion.getHeader("User-Agent");
        if (agente != null && agente.length() > 255) {
            agente = agente.substring(0, 255);
        }
        return identidad.autenticar(c.usuario(), c.clave(), peticion.getRemoteAddr(), agente);
    }

    @GetMapping("/sesion")
    DatosSesion sesion(@AuthenticationPrincipal UsuarioAutenticado u) {
        return new DatosSesion(u.nombreUsuario(), u.rol());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@AuthenticationPrincipal UsuarioAutenticado u) {
        identidad.cerrarSesion(u.idSesion());
    }
}
