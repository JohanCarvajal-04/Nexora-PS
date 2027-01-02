package ec.edu.uteq.nexora.controller;

import ec.edu.uteq.nexora.repository.ContactoAlternativo;
import ec.edu.uteq.nexora.repository.Paciente;
import ec.edu.uteq.nexora.service.PacienteService;
import ec.edu.uteq.nexora.service.PacienteService.ContactoIndicado;
import ec.edu.uteq.nexora.service.PacienteService.DatosContacto;
import ec.edu.uteq.nexora.service.PacienteService.Identidad;
import ec.edu.uteq.nexora.service.UsuarioAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Pacientes: los gestiona recepción y los busca también el médico (RF-04 a RF-06; A12, SD-02). */
@RestController
@RequestMapping("/api/v1/pacientes")
@PreAuthorize("hasRole('RECEPCIONISTA')")
class PacienteController {
    /** Al menos un carácter visible y ninguno de control. */
    private static final String TEXTO = "(?=.*\\S)\\P{Cntrl}+";
    private static final String TELEFONO = "\\+?[0-9]{7,19}";
    /** La base exige un punto en el dominio (ck_paciente_correo); @Email no lo comprueba. */
    private static final String CORREO = "[^@\\s]{1,120}@[^@\\s]{1,120}\\.[^@\\s]{1,120}";

    record ContactoAlternativoDTO(
            @NotNull @Pattern(regexp = TEXTO) @Size(max = 80) String nombre,
            @NotNull @Pattern(regexp = TELEFONO) String telefono,
            @NotNull Boolean autorizado) {
        static ContactoAlternativoDTO de(ContactoAlternativo c) {
            return c == null ? null : new ContactoAlternativoDTO(c.getNombre(), c.getTelefono(),
                    c.isAutorizacionUso());
        }

        ContactoIndicado indicado() {
            return new ContactoIndicado(nombre, telefono, autorizado);
        }
    }

    record PacienteNuevo(
            @NotNull @Pattern(regexp = "Cedula|Pasaporte|Otro") String tipoIdentificacion,
            @NotNull @Pattern(regexp = "[A-Za-z0-9-]{1,20}") String numeroIdentificacion,
            @NotNull @Pattern(regexp = TEXTO) @Size(max = 80) String nombres,
            @NotNull @Pattern(regexp = TEXTO) @Size(max = 80) String apellidos,
            @NotNull LocalDate fechaNacimiento,
            @NotNull @Pattern(regexp = TEXTO) @Size(max = 200) String direccion,
            @NotNull @Pattern(regexp = TELEFONO) String telefono,
            @Email @Pattern(regexp = CORREO) @Size(max = 120) String correo,
            @Valid ContactoAlternativoDTO contactoAlternativo) {
        Identidad identidad() {
            return new Identidad(tipoIdentificacion, numeroIdentificacion, nombres, apellidos, fechaNacimiento);
        }

        DatosContacto contacto() {
            return datos(direccion, telefono, correo, contactoAlternativo);
        }
    }

    record CambioContacto(
            @NotNull @Pattern(regexp = TEXTO) @Size(max = 200) String direccion,
            @NotNull @Pattern(regexp = TELEFONO) String telefono,
            @Email @Pattern(regexp = CORREO) @Size(max = 120) String correo,
            @Valid ContactoAlternativoDTO contactoAlternativo) {
        DatosContacto contacto() {
            return datos(direccion, telefono, correo, contactoAlternativo);
        }
    }

    /** contactoPendiente avisa que falta el correo (RF-04 a). */
    record PacienteDTO(Long id, String tipoIdentificacion, String numeroIdentificacion, String nombres,
                       String apellidos, LocalDate fechaNacimiento, String direccion, String telefono, String correo,
                       boolean contactoPendiente, ContactoAlternativoDTO contactoAlternativo) {
        static PacienteDTO de(Paciente p) {
            return new PacienteDTO(p.getId(), p.getTipoIdentificacion(), p.getNumeroIdentificacion(), p.getNombres(),
                    p.getApellidos(), p.getFechaNacimiento(), p.getDireccion(), p.getTelefono(), p.getCorreo(),
                    !p.tieneCorreo(), ContactoAlternativoDTO.de(p.getContacto()));
        }

        /** Lo que muestra la pantalla del médico en el A13. */
        PacienteDTO soloIdentificacion() {
            return new PacienteDTO(id, tipoIdentificacion, numeroIdentificacion, nombres, apellidos, null, null, null,
                    correo, contactoPendiente, null);
        }
    }

    private final PacienteService pacientes;

    PacienteController(PacienteService pacientes) {
        this.pacientes = pacientes;
    }

    private static DatosContacto datos(String direccion, String telefono, String correo,
                                       ContactoAlternativoDTO alternativo) {
        return new DatosContacto(direccion, telefono, correo, alternativo == null ? null : alternativo.indicado());
    }

    /** El médico no recibe nacimiento, dirección, teléfono ni contacto alternativo (RF-05, RN-11). */
    @GetMapping
    @PreAuthorize("hasAnyRole('RECEPCIONISTA', 'MEDICO')")
    List<PacienteDTO> buscar(@RequestParam @Pattern(regexp = TEXTO) @Size(max = 80) String q,
                             @AuthenticationPrincipal UsuarioAutenticado quien) {
        boolean esRecepcion = "Recepcionista".equals(quien.rol());
        return pacientes.buscar(q).stream().map(PacienteDTO::de)
                .map(p -> esRecepcion ? p : p.soloIdentificacion()).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PacienteDTO registrar(@Valid @RequestBody PacienteNuevo p, @AuthenticationPrincipal UsuarioAutenticado quien) {
        return PacienteDTO.de(pacientes.registrar(p.identidad(), p.contacto(), quien.idUsuario()));
    }

    @PutMapping("/{id}/contacto")
    PacienteDTO actualizarContacto(@PathVariable Long id, @Valid @RequestBody CambioContacto c,
                                   @AuthenticationPrincipal UsuarioAutenticado quien) {
        return PacienteDTO.de(pacientes.actualizarContacto(id, c.contacto(), quien.idUsuario()));
    }
}
