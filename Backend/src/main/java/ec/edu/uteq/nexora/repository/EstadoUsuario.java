package ec.edu.uteq.nexora.repository;

import jakarta.persistence.EnumeratedValue;

public enum EstadoUsuario {
    ACTIVO("Activo"), INACTIVO("Inactivo");

    /** Texto que guarda la base (A9). El nombre en mayúsculas es el del A10. */
    @EnumeratedValue
    final String valor;

    EstadoUsuario(String valor) {
        this.valor = valor;
    }
}
