package ec.edu.uteq.nexora.service;

import java.time.Instant;

public record SesionIniciada(String token, String rol, Instant expiracion) {
}
