package ec.edu.uteq.nexora.controller;

import ec.edu.uteq.nexora.controller.EspecialidadController.EspecialidadDTO;
import ec.edu.uteq.nexora.repository.EstadoMedico;
import ec.edu.uteq.nexora.repository.Medico;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.service.MedicoService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Médicos: los gestiona el administrador; recepción consulta los activos (RF-07). */
@RestController
@RequestMapping("/api/v1/medicos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
class MedicoController {
    private static final String CON_TEXTO = "(?s).*\\S.*";

    record MedicoNuevo(
            @NotBlank @Size(max = 80) String nombres,
            @NotBlank @Size(max = 80) String apellidos,
            @NotNull Long idEspecialidad,
            @NotNull EstadoMedico estado) {
    }

    record CambioMedico(
            @Pattern(regexp = CON_TEXTO) @Size(max = 80) String nombres,
            @Pattern(regexp = CON_TEXTO) @Size(max = 80) String apellidos,
            Long idEspecialidad,
            EstadoMedico estado) {
    }

    record VinculoCuenta(@NotNull Long idUsuario) {
    }

    record CuentaDTO(Long id, String usuario) {
    }

    record MedicoDTO(Long id, String nombres, String apellidos, EspecialidadDTO especialidad, EstadoMedico estado,
                     CuentaDTO cuenta) {
        static MedicoDTO de(Medico m) {
            Usuario u = m.getUsuario();
            return new MedicoDTO(m.getId(), m.getNombres(), m.getApellidos(), EspecialidadDTO.de(m.getEspecialidad()),
                    m.getEstado(), u == null ? null : new CuentaDTO(u.getId(), u.getNombreUsuario()));
        }

        MedicoDTO sinCuenta() {
            return new MedicoDTO(id, nombres, apellidos, especialidad, estado, null);
        }
    }

    private final MedicoService medicos;

    MedicoController(MedicoService medicos) {
        this.medicos = medicos;
    }

    /** Recepción recibe solo los activos y sin su cuenta de acceso. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
    List<MedicoDTO> listar(@RequestParam(required = false) EstadoMedico estado,
                           @AuthenticationPrincipal UsuarioAutenticado quien) {
        if ("Administrador".equals(quien.rol())) {
            return medicos.listar(estado).stream().map(MedicoDTO::de).toList();
        }
        return medicos.listar(EstadoMedico.ACTIVO).stream().map(m -> MedicoDTO.de(m).sinCuenta()).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    MedicoDTO registrar(@Valid @RequestBody MedicoNuevo m, @AuthenticationPrincipal UsuarioAutenticado quien) {
        return MedicoDTO.de(medicos.registrar(m.nombres(), m.apellidos(), m.idEspecialidad(), m.estado(),
                quien.idUsuario()));
    }

    @PatchMapping("/{id}")
    MedicoDTO modificar(@PathVariable Long id, @Valid @RequestBody CambioMedico c,
                        @AuthenticationPrincipal UsuarioAutenticado quien) {
        return MedicoDTO.de(medicos.modificar(id, c.nombres(), c.apellidos(), c.idEspecialidad(), c.estado(),
                quien.idUsuario()));
    }

    @PutMapping("/{id}/cuenta")
    MedicoDTO vincularCuenta(@PathVariable Long id, @Valid @RequestBody VinculoCuenta v,
                             @AuthenticationPrincipal UsuarioAutenticado quien) {
        return MedicoDTO.de(medicos.vincularCuenta(id, v.idUsuario(), quien.idUsuario()));
    }
}
