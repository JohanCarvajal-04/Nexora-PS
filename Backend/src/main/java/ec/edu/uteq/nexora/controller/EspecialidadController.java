package ec.edu.uteq.nexora.controller;

import ec.edu.uteq.nexora.repository.Especialidad;
import ec.edu.uteq.nexora.service.MedicoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Especialidades de los médicos: solo el administrador (RF-07). */
@RestController
@RequestMapping("/api/v1/especialidades")
@PreAuthorize("hasRole('ADMINISTRADOR')")
class EspecialidadController {
    record EspecialidadNueva(@NotBlank @Size(max = 80) String nombre) {
    }

    record EspecialidadDTO(Long id, String nombre) {
        static EspecialidadDTO de(Especialidad e) {
            return new EspecialidadDTO(e.getId(), e.getNombre());
        }
    }

    private final MedicoService medicos;

    EspecialidadController(MedicoService medicos) {
        this.medicos = medicos;
    }

    @GetMapping
    List<EspecialidadDTO> listar() {
        return medicos.listarEspecialidades().stream().map(EspecialidadDTO::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EspecialidadDTO registrar(@Valid @RequestBody EspecialidadNueva e) {
        return EspecialidadDTO.de(medicos.registrarEspecialidad(e.nombre()));
    }
}
