package ec.edu.uteq.nexora.repository;

import jakarta.persistence.EnumeratedValue;

public enum EstadoSesion {
    ACTIVA("Activa"), CERRADA("Cerrada"), EXPIRADA("Expirada"), REVOCADA("Revocada");

    /** Texto que guarda la base (A9). El nombre en mayúsculas es el del A10. */
    @EnumeratedValue
    final String valor;

    EstadoSesion(String valor) {
        this.valor = valor;
    }
}
