package ec.edu.uteq.nexora.controller;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import ec.edu.uteq.nexora.repository.Medico;
import ec.edu.uteq.nexora.repository.TipoBloqueo;
import ec.edu.uteq.nexora.service.HorarioService;
import ec.edu.uteq.nexora.service.HorarioService.CitaBloqueada;
import ec.edu.uteq.nexora.service.HorarioService.DetalleBloqueo;
import ec.edu.uteq.nexora.service.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Feriados, cierres y ausencias: solo el administrador (RF-09; A12, SD-03). Horas de Ecuador. */
@RestController
@RequestMapping("/api/v1/bloqueos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
class BloqueoController {
    /** Con "uuuu" y sin tolerancia se rechaza el 30 de febrero. */
    private static final String FECHA_HORA = "uuuu-MM-dd'T'HH:mm";

    record BloqueoNuevo(
            @NotNull TipoBloqueo tipo,
            Long idMedico,
            @NotNull @JsonFormat(pattern = FECHA_HORA, lenient = OptBoolean.FALSE) LocalDateTime inicio,
            @NotNull @JsonFormat(pattern = FECHA_HORA, lenient = OptBoolean.FALSE) LocalDateTime fin,
            @NotBlank @Size(max = 200) String motivo) {
    }

    record CambioBloqueo(
            @JsonFormat(pattern = FECHA_HORA, lenient = OptBoolean.FALSE) LocalDateTime inicio,
            @JsonFormat(pattern = FECHA_HORA, lenient = OptBoolean.FALSE) LocalDateTime fin,
            @Pattern(regexp = "(?s).*\\S.*") @Size(max = 200) String motivo) {
    }

    record MedicoBloqueado(Long id, String nombre) {
        static MedicoBloqueado de(Medico m) {
            return m == null ? null : new MedicoBloqueado(m.getId(), m.getNombres() + " " + m.getApellidos());
        }
    }

    /** Sin datos del paciente: el administrador no los necesita para gestionar el bloqueo. */
    record CitaAfectadaDTO(Long id, String medico, @JsonFormat(pattern = FECHA_HORA) LocalDateTime inicio,
                           @JsonFormat(pattern = FECHA_HORA) LocalDateTime fin) {
        static CitaAfectadaDTO de(CitaBloqueada c) {
            return new CitaAfectadaDTO(c.id(), c.medico(), c.inicio(), c.fin());
        }
    }

    record BloqueoDTO(Long id, TipoBloqueo tipo, MedicoBloqueado medico,
                      @JsonFormat(pattern = FECHA_HORA) LocalDateTime inicio,
                      @JsonFormat(pattern = FECHA_HORA) LocalDateTime fin, String motivo,
                      List<CitaAfectadaDTO> citasAfectadas) {
        static BloqueoDTO de(DetalleBloqueo d) {
            return new BloqueoDTO(d.bloqueo().getId(), d.bloqueo().getTipo(),
                    MedicoBloqueado.de(d.bloqueo().getMedico()), d.inicio(), d.fin(), d.bloqueo().getMotivo(),
                    d.citas().stream().map(CitaAfectadaDTO::de).toList());
        }
    }

    private final HorarioService horarios;

    BloqueoController(HorarioService horarios) {
        this.horarios = horarios;
    }

    /** Los vigentes y futuros, o los que ya terminaron. */
    @GetMapping
    List<BloqueoDTO> listar(@RequestParam(defaultValue = "false") boolean pasados) {
        return horarios.listarBloqueos(pasados).stream().map(BloqueoDTO::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BloqueoDTO registrar(@Valid @RequestBody BloqueoNuevo b, @AuthenticationPrincipal UsuarioAutenticado quien) {
        return BloqueoDTO.de(horarios.registrarBloqueo(b.tipo(), b.idMedico(), b.inicio(), b.fin(), b.motivo(),
                quien.idUsuario()));
    }

    @PatchMapping("/{id}")
    BloqueoDTO corregir(@PathVariable Long id, @Valid @RequestBody CambioBloqueo c,
                        @AuthenticationPrincipal UsuarioAutenticado quien) {
        return BloqueoDTO.de(horarios.corregirBloqueo(id, c.inicio(), c.fin(), c.motivo(), quien.idUsuario()));
    }
}
