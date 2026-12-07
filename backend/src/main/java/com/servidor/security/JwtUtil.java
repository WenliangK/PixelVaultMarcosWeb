package com.servidor.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    public static final String ROL_POR_DEFECTO = "CLIENTE";

    @Value("${pixelvault.jwt.secret:pixelvault-secret-key-cambiar-en-produccion-2026}")
    private String secret;

    @Value("${pixelvault.jwt.expiration-ms:7200000}") // 2 horas
    private long expirationMs;

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    /** Genera un token para un cliente (rol CLIENTE). */
    public String generarToken(Long usuarioId, String username) {
        return generarToken(usuarioId, username, ROL_POR_DEFECTO);
    }

    /** Genera un token que incluye el rol, usado por Spring Security para autorizar. */
    public String generarToken(Long usuarioId, String username, String rol) {
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + expirationMs);
        return Jwts.builder()
                .setSubject(username)
                .claim("id", usuarioId)
                .claim("username", username)
                .claim("rol", rol == null || rol.isBlank() ? ROL_POR_DEFECTO : rol)
                .setIssuedAt(ahora)
                .setExpiration(expiracion)
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims validarYObtenerClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public boolean esTokenValido(String token) {
        try {
            validarYObtenerClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
