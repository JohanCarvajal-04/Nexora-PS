package ec.edu.uteq.nexora.repository;

import jakarta.persistence.EnumeratedValue;

/** Solo la ausencia es de un médico; el feriado y el cierre son de todo el establecimiento. */
public enum TipoBloqueo {
    FERIADO("Feriado"), AUSENCIA("Ausencia"), CIERRE("Cierre");

    /** Texto que guarda la base (A9). El nombre en mayúsculas es el del A10. */
    @EnumeratedValue
    final String valor;

    TipoBloqueo(String valor) {
        this.valor = valor;
    }
}
