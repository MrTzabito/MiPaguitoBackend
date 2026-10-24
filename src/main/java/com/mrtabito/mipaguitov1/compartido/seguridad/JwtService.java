package com.mrtabito.mipaguitov1.compartido.seguridad;

import com.mrtabito.mipaguitov1.autenticacion.dominio.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

// Emite y lee JWT firmados con HS256. Cada token lleva un "tipo" para que uno no sirva en el lugar de otro
@Component
public class JwtService {

    private static final String TIPO_ACCESO = "acceso";

    private final SecretKey clave;
    private final Duration duracionAcceso;
    private final Clock reloj;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${mipaguito.jwt.acceso-minutos}") long minutosAcceso,
                      Clock reloj) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracionAcceso = Duration.ofMinutes(minutosAcceso);
        this.reloj = reloj;
    }

    public String emitirAcceso(Long usuarioId, Rol rol, Long negocioId) {
        JwtBuilder builder = construir(usuarioId, TIPO_ACCESO, duracionAcceso)
                .claim("rol", rol.name());
        if (negocioId != null) {
            builder.claim("negocio_id", negocioId);
        }
        return builder.compact();
    }

    public Long leerAcceso(String token) {
        return leer(token, TIPO_ACCESO);
    }

    public long duracionAccesoSegundos() {
        return duracionAcceso.toSeconds();
    }

    private JwtBuilder construir(Long usuarioId, String tipo, Duration duracion) {
        Instant ahora = Instant.now(reloj);
        return Jwts.builder()
                .subject(String.valueOf(usuarioId))
                .claim("tipo", tipo)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave);
    }

    private Long leer(String token, String tipoEsperado) {
        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (!tipoEsperado.equals(claims.get("tipo", String.class))) {
            throw new JwtException("Tipo de token incorrecto");
        }
        return Long.valueOf(claims.getSubject());
    }
}
