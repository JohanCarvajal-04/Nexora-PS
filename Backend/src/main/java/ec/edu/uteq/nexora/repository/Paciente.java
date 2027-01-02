package ec.edu.uteq.nexora.repository;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import java.time.LocalDate;

/** Paciente de la clínica. No tiene cuenta (RF-04). */
@Entity
public class Paciente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_paciente")
    private Long id;

    private String tipoIdentificacion;
    private String numeroIdentificacion;
    private String nombres;
    private String apellidos;
    private LocalDate fechaNacimiento;
    private String direccion;
    private String telefono;
    private String correo;

    /** Opcional; como máximo uno (RN-11). */
    @OneToOne(mappedBy = "paciente", cascade = CascadeType.PERSIST)
    private ContactoAlternativo contacto;

    protected Paciente() {
    }

    public Paciente(String tipoIdentificacion, String numeroIdentificacion, String nombres, String apellidos,
                    LocalDate fechaNacimiento) {
        this.tipoIdentificacion = tipoIdentificacion;
        this.numeroIdentificacion = numeroIdentificacion;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.fechaNacimiento = fechaNacimiento;
    }

    public Long getId() {
        return id;
    }

    public String getTipoIdentificacion() {
        return tipoIdentificacion;
    }

    public String getNumeroIdentificacion() {
        return numeroIdentificacion;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public ContactoAlternativo getContacto() {
        return contacto;
    }

    public boolean tieneCorreo() {
        return correo != null;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    /** Registra el contacto alternativo o actualiza el que ya existe. */
    public void autorizarContacto(String nombre, String telefonoContacto) {
        if (contacto == null) {
            contacto = new ContactoAlternativo(this);
        }
        contacto.autorizar(nombre, telefonoContacto);
    }
}
