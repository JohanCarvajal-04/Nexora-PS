package ec.edu.uteq.nexora.controller;

import com.fasterxml.jackson.annotation.JsonFormat;
import ec.edu.uteq.nexora.controller.EspecialidadController.EspecialidadDTO;
import ec.edu.uteq.nexora.repository.DuracionConsultaRepository.DuracionPorTipo;
import ec.edu.uteq.nexora.repository.EstadoHorario;
import ec.edu.uteq.nexora.repository.EstadoMedico;
import ec.edu.uteq.nexora.repository.HorarioAtencion;
import ec.edu.uteq.nexora.repository.Medico;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.service.HorarioService;
import ec.edu.uteq.nexora.service.MedicoService;
import ec.edu.uteq.nexora.service.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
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

/** Médicos, franjas y duraciones: los gestiona el administrador (RF-07, RF-08; A12, SD-13). */
@RestController
@RequestMapping("/api/v1/medicos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
class MedicoController {
    private static final String CON_TEXTO = "(?s).*\\S.*";
    private static final String HORA = "HH:mm";
    /** Una cita empieza y termina el mismo día. */
    private static final int MINUTOS_DEL_DIA = 1440;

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

    /** El día va de 1 (lunes) a 7 (domingo). */
    record FranjaNueva(
            @NotNull @Min(1) @Max(7) Integer dia,
            @NotNull @JsonFormat(pattern = HORA) LocalTime inicio,
            @NotNull @JsonFormat(pattern = HORA) LocalTime fin) {
    }

    record CambioFranja(
            @Min(1) @Max(7) Integer dia,
            @JsonFormat(pattern = HORA) LocalTime inicio,
            @JsonFormat(pattern = HORA) LocalTime fin,
            EstadoHorario estado) {
    }

    record HorarioDTO(Long id, int dia, @JsonFormat(pattern = HORA) LocalTime inicio,
                      @JsonFormat(pattern = HORA) LocalTime fin, EstadoHorario estado) {
        static HorarioDTO de(HorarioAtencion h) {
            return new HorarioDTO(h.getId(), h.getDiaSemana(), h.getHoraInicio(), h.getHoraFin(), h.getEstado());
        }
    }

    record Minutos(@NotNull @Min(1) @Max(MINUTOS_DEL_DIA) Integer minutos) {
    }

    record DuracionDTO(Long idTipo, String tipo, Integer minutos) {
        static DuracionDTO de(DuracionPorTipo d) {
            return new DuracionDTO(d.idTipo(), d.tipo(), d.minutos());
        }
    }

    private final MedicoService medicos;
    private final HorarioService horarios;

    MedicoController(MedicoService medicos, HorarioService horarios) {
        this.medicos = medicos;
        this.horarios = horarios;
    }

    /** Recepción recibe solo los activos y un médico solo su ficha, ambos sin la cuenta de acceso. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA', 'MEDICO')")
    List<MedicoDTO> listar(@RequestParam(required = false) EstadoMedico estado,
                           @AuthenticationPrincipal UsuarioAutenticado quien) {
        if ("Administrador".equals(quien.rol())) {
            return medicos.listar(estado).stream().map(MedicoDTO::de).toList();
        }
        return medicos.listar(EstadoMedico.ACTIVO).stream()
                .filter(m -> !"Médico".equals(quien.rol()) || esSuya(m, quien))
                .map(m -> MedicoDTO.de(m).sinCuenta()).toList();
    }

    private static boolean esSuya(Medico m, UsuarioAutenticado quien) {
        return m.getUsuario() != null && m.getUsuario().getId().equals(quien.idUsuario());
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

    @GetMapping("/{id}/horarios")
    List<HorarioDTO> franjas(@PathVariable Long id) {
        return horarios.listarFranjas(id).stream().map(HorarioDTO::de).toList();
    }

    @PostMapping("/{id}/horarios")
    @ResponseStatus(HttpStatus.CREATED)
    HorarioDTO agregarFranja(@PathVariable Long id, @Valid @RequestBody FranjaNueva f,
                             @AuthenticationPrincipal UsuarioAutenticado quien) {
        return HorarioDTO.de(horarios.agregarFranja(id, f.dia(), f.inicio(), f.fin(), quien.idUsuario()));
    }

    @PatchMapping("/{id}/horarios/{idHorario}")
    HorarioDTO modificarFranja(@PathVariable Long id, @PathVariable Long idHorario,
                               @Valid @RequestBody CambioFranja c,
                               @AuthenticationPrincipal UsuarioAutenticado quien) {
        return HorarioDTO.de(horarios.modificarFranja(id, idHorario, c.dia(), c.inicio(), c.fin(), c.estado(),
                quien.idUsuario()));
    }

    @GetMapping("/{id}/duraciones")
    List<DuracionDTO> duraciones(@PathVariable Long id) {
        return horarios.listarDuraciones(id).stream().map(DuracionDTO::de).toList();
    }

    @PutMapping("/{id}/duraciones/{idTipo}")
    DuracionDTO definirDuracion(@PathVariable Long id, @PathVariable Long idTipo, @Valid @RequestBody Minutos m,
                                @AuthenticationPrincipal UsuarioAutenticado quien) {
        return DuracionDTO.de(horarios.definirDuracion(id, idTipo, m.minutos(), quien.idUsuario()));
    }
}
