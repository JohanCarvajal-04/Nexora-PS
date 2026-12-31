package ec.edu.uteq.nexora.negocio;

public class SesionNoValidaException extends RuntimeException {
    public SesionNoValidaException(String mensaje) {
        super(mensaje);
    }
}
