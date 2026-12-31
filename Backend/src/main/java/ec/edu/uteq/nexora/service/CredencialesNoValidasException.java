package ec.edu.uteq.nexora.service;

public class CredencialesNoValidasException extends RuntimeException {
    public CredencialesNoValidasException() {
        super("Usuario o contraseña incorrectos.");
    }
}
