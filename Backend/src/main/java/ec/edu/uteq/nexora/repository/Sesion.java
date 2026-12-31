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
public class Sesion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sesion")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    private String tokenHash;
    private Instant fechaEmision;
    private Instant fechaExpiracion;
    private Instant fechaUltimoUso;

    @Enumerated(EnumType.STRING)
    private EstadoSesion estado = EstadoSesion.ACTIVA;

    private Instant fechaRevocacion;
    private String motivoRevocacion;
    private String ipOrigen;
    private String agenteUsuario;

    protected Sesion() {
    }

    public Sesion(Usuario usuario, String tokenHash, Instant emision, Instant expiracion,
                  String ipOrigen, String agenteUsuario) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.fechaEmision = emision;
        this.fechaUltimoUso = emision;
        this.fechaExpiracion = expiracion;
        this.ipOrigen = ipOrigen;
        this.agenteUsuario = agenteUsuario;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Instant getFechaUltimoUso() {
        return fechaUltimoUso;
    }

    public boolean estaVigente(Instant ahora) {
        return estado == EstadoSesion.ACTIVA && ahora.isBefore(fechaExpiracion);
    }
}
