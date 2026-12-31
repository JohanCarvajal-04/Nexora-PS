package ec.edu.uteq.nexora.controller;

import com.fasterxml.jackson.annotation.JsonFormat;
import ec.edu.uteq.nexora.service.DisponibilidadService;
import ec.edu.uteq.nexora.service.DisponibilidadService.Disponibilidad;
import ec.edu.uteq.nexora.service.UsuarioAutenticado;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Lo que necesita el formulario de citas para ofrecer intervalos (RF-10; A12, SD-04). */
@RestController
@RequestMapping("/api/v1")
class DisponibilidadController {
    private static final String FECHA_HORA = "yyyy-MM-dd'T'HH:mm";

    record TipoConsultaDTO(Long id, String nombre) {
    }

    /** Hora local de Ecuador. */
    record IntervaloDTO(@JsonFormat(pattern = FECHA_HORA) LocalDateTime inicio,
                        @JsonFormat(pattern = FECHA_HORA) LocalDateTime fin) {
    }

    record DisponibilidadDTO(Integer minutos, List<IntervaloDTO> intervalos, String motivo) {
        static DisponibilidadDTO de(Disponibilidad d) {
            return new DisponibilidadDTO(d.minutos(),
                    d.intervalos().stream().map(i -> new IntervaloDTO(i.inicio(), i.fin())).toList(), d.motivo());
        }
    }

    private final DisponibilidadService disponibilidad;

    DisponibilidadController(DisponibilidadService disponibilidad) {
        this.disponibilidad = disponibilidad;
    }

    @GetMapping("/tipos-consulta")
    List<TipoConsultaDTO> tipos() {
        return disponibilidad.listarTipos().stream().map(t -> new TipoConsultaDTO(t.getId(), t.getNombre())).toList();
    }

    @GetMapping("/medicos/{id}/disponibilidad")
    @PreAuthorize("hasAnyRole('RECEPCIONISTA', 'MEDICO')")
    DisponibilidadDTO disponibilidad(@PathVariable Long id,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                     @RequestParam Long tipo, @AuthenticationPrincipal UsuarioAutenticado quien) {
        return DisponibilidadDTO.de(disponibilidad.intervalosLibres(id, fecha, tipo, quien));
    }
}
