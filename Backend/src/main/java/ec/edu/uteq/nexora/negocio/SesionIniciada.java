package ec.edu.uteq.nexora.negocio;

import java.time.Instant;

public record SesionIniciada(String token, String rol, Instant expiracion) {
}
