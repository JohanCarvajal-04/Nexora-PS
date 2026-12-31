package ec.edu.uteq.nexora.service;

public class SesionNoValidaException extends RuntimeException {
    public SesionNoValidaException(String mensaje) {
        super(mensaje);
    }
}
