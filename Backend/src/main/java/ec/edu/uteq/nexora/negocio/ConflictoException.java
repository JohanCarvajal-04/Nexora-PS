package ec.edu.uteq.nexora.negocio;

/** Choca con lo que ya está registrado. Responde 409. */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
