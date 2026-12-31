package ec.edu.uteq.nexora.negocio;

public class CredencialesNoValidasException extends RuntimeException {
    public CredencialesNoValidasException() {
        super("Usuario o contraseña incorrectos.");
    }
}
