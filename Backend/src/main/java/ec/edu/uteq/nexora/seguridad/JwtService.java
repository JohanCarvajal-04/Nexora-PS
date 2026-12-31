package ec.edu.uteq.nexora.seguridad;

import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Firma y verificación del JWT. Adaptado de ARTISYNC (licencia MIT; Bone N., Carvajal J.,
 * Figueroa B., Rios J.): sin Redis ni token de renovación, porque aquí la sesión vive en la base.
 */
@Service
public class JwtService {
    private static final String EMISOR = "nexora";

    private final SecretKey clave;
    private final JwtParser lector;

    public JwtService(@Value("${nexora.jwt.clave}") String secreto) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_CLAVE debe tener al menos 32 caracteres.");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.lector = Jwts.parser().verifyWith(clave).requireIssuer(EMISOR).build();
    }

    public String firmar(Long idUsuario, Instant emision, Instant expiracion) {
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(EMISOR)
                .subject(idUsuario.toString())
                .issuedAt(Date.from(emision))
                .expiration(Date.from(expiracion))
                .signWith(clave)
                .compact();
    }

    /** Lanza JwtException si la firma no es válida o el token venció. */
    public void verificar(String token) {
        lector.parseSignedClaims(token);
    }
}
