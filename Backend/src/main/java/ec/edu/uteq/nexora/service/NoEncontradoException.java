package ec.edu.uteq.nexora.service;

/** Lo que se pide no existe. Responde 404. */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
