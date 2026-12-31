package ec.edu.uteq.nexora.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

@Entity
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_rol")
    private Rol rol;

    private String nombreUsuario;
    private String credencialDerivada;

    @Enumerated(EnumType.STRING)
    private EstadoUsuario estado;

    private Instant fechaCreacion = Instant.now();

    protected Usuario() {
    }

    public Usuario(String nombreUsuario, String credencialDerivada, Rol rol, EstadoUsuario estado) {
        this.nombreUsuario = nombreUsuario;
        this.credencialDerivada = credencialDerivada;
        this.rol = rol;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public Rol getRol() {
        return rol;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getCredencialDerivada() {
        return credencialDerivada;
    }

    public boolean estaActivo() {
        return estado == EstadoUsuario.ACTIVO;
    }

    public EstadoUsuario getEstado() {
        return estado;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public void setEstado(EstadoUsuario estado) {
        this.estado = estado;
    }
}
