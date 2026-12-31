package ec.edu.uteq.nexora.service;

/** Un dato no cumple una regla del negocio. Responde 400. */
public class DatosNoValidosException extends RuntimeException {
    public DatosNoValidosException(String mensaje) {
        super(mensaje);
    }
}
