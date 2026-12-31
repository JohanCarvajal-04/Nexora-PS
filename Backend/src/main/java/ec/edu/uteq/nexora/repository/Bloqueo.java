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

/** Periodo sin atención (RF-09). El fin no está incluido. */
@Entity
public class Bloqueo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bloqueo")
    private Long id;

    /** Solo en las ausencias. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_medico")
    private Medico medico;

    @Enumerated(EnumType.STRING)
    private TipoBloqueo tipo;
    private Instant fechaHoraInicio;
    private Instant fechaHoraFin;
    private String motivo;
    private Instant fechaRegistro = Instant.now();

    protected Bloqueo() {
    }

    public Bloqueo(TipoBloqueo tipo, Medico medico, Instant fechaHoraInicio, Instant fechaHoraFin, String motivo) {
        this.tipo = tipo;
        this.medico = medico;
        this.fechaHoraInicio = fechaHoraInicio;
        this.fechaHoraFin = fechaHoraFin;
        this.motivo = motivo;
    }

    public Long getId() {
        return id;
    }

    public Medico getMedico() {
        return medico;
    }

    public TipoBloqueo getTipo() {
        return tipo;
    }

    public Instant getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    public Instant getFechaHoraFin() {
        return fechaHoraFin;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setFechaHoraInicio(Instant fechaHoraInicio) {
        this.fechaHoraInicio = fechaHoraInicio;
    }

    public void setFechaHoraFin(Instant fechaHoraFin) {
        this.fechaHoraFin = fechaHoraFin;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
