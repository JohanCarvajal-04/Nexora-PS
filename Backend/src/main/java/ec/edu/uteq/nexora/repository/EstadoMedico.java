package ec.edu.uteq.nexora.repository;

import jakarta.persistence.EnumeratedValue;

public enum EstadoMedico {
    ACTIVO("Activo"), INACTIVO("Inactivo");

    /** Texto que guarda la base (A9). El nombre en mayúsculas es el del A10. */
    @EnumeratedValue
    final String valor;

    EstadoMedico(String valor) {
        this.valor = valor;
    }
}
