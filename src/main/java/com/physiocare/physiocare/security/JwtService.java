package com.physiocare.physiocare.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.function.Function;

/**
 * Requiere en application.properties (o variables de entorno):
 *
 *   jwt.secret=<clave de al menos 256 bits, ej. generada con openssl rand -base64 32>
 *   jwt.expiration-ms=86400000   (24 horas, ajustar a gusto)
 *
 * API de jjwt 0.12.x (rompió compatibilidad con 0.11.x y anteriores):
 *   - Jwts.parserBuilder() YA NO EXISTE -> usar Jwts.parser() directo
 *   - parseClaimsJws(token) -> ahora parseSignedClaims(token)
 *   - .getBody() -> ahora .getPayload()
 *   - setSigningKey(...) -> ahora verifyWith(SecretKey)
 */
@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms:86400000}")
    private long expirationMs;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(UsuarioPrincipal principal) {
        return Jwts.builder()
                .subject(principal.getUsername())
                .claim("idUsuario", principal.getIdUsuario())
                .claim("rol", principal.getNombreRol())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public boolean isTokenValid(String token, UsuarioPrincipal principal) {
        String username = extractUsername(token);
        return username.equals(principal.getUsername()) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claimsResolver.apply(claims);
    }
}