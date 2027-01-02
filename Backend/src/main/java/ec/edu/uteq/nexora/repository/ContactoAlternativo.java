package ec.edu.uteq.nexora.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import java.time.Instant;

/** Persona a quien llamar si el correo falla (RF-06). No recibe correos automáticos (RN-11). */
@Entity
public class ContactoAlternativo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contacto")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_paciente")
    private Paciente paciente;

    private String nombre;
    private String telefono;
    private boolean autorizacionUso;
    private Instant fechaAutorizacion;

    protected ContactoAlternativo() {
    }

    ContactoAlternativo(Paciente paciente) {
        this.paciente = paciente;
    }

    public String getNombre() {
        return nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public boolean isAutorizacionUso() {
        return autorizacionUso;
    }

    /** Si nada cambia, conserva la fecha de la autorización anterior. */
    void autorizar(String nombreNuevo, String telefonoNuevo) {
        if (autorizacionUso && nombreNuevo.equals(nombre) && telefonoNuevo.equals(telefono)) {
            return;
        }
        nombre = nombreNuevo;
        telefono = telefonoNuevo;
        autorizacionUso = true;
        fechaAutorizacion = Instant.now();
    }
}
