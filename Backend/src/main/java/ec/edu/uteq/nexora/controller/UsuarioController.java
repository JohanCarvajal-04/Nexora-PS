package ec.edu.uteq.nexora.controller;

import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.service.IdentidadService;
import ec.edu.uteq.nexora.service.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cuentas del personal: solo el administrador (RF-03). */
@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
class UsuarioController {
    record CuentaNueva(
            @NotNull @Pattern(regexp = "[A-Za-z0-9._-]{3,50}") String usuario,
            @NotBlank @Size(min = 8, max = 72) String clave,
            @NotBlank String rol,
            @NotNull EstadoUsuario estado) {
    }

    record CambioCuenta(String rol, EstadoUsuario estado) {
    }

    /** Nunca incluye la credencial. */
    record UsuarioDTO(Long id, String usuario, String rol, EstadoUsuario estado) {
        static UsuarioDTO de(Usuario u) {
            return new UsuarioDTO(u.getId(), u.getNombreUsuario(), u.getRol().getNombre(), u.getEstado());
        }
    }

    record RolDTO(String nombre, String descripcion) {
    }

    private final IdentidadService identidad;

    UsuarioController(IdentidadService identidad) {
        this.identidad = identidad;
    }

    @GetMapping
    List<UsuarioDTO> listar() {
        return identidad.listar().stream().map(UsuarioDTO::de).toList();
    }

    @GetMapping("/roles")
    List<RolDTO> roles() {
        return identidad.listarRoles().stream().map(r -> new RolDTO(r.getNombre(), r.getDescripcion())).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    UsuarioDTO registrar(@Valid @RequestBody CuentaNueva c) {
        return UsuarioDTO.de(identidad.registrar(c.usuario(), c.clave(), c.rol(), c.estado()));
    }

    @PatchMapping("/{id}")
    UsuarioDTO modificar(@PathVariable Long id, @RequestBody CambioCuenta c,
                         @AuthenticationPrincipal UsuarioAutenticado quien) {
        return UsuarioDTO.de(identidad.modificar(id, c.rol(), c.estado(), quien.idUsuario()));
    }
}
