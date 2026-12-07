package com.servidor.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lee el token JWT de la cabecera Authorization y, si es valido, registra al usuario
 * y su rol en el contexto de Spring Security. La decision de permitir o negar el acceso
 * la toma SecurityConfig (autorizacion por rutas y roles).
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwtUtil.validarYObtenerClaims(header.substring(7));
                // toString()->parseLong: JJWT puede deserializar el numero como Integer o Long.
                Long usuarioId = Long.parseLong(claims.get("id").toString());
                Object rolClaim = claims.get("rol");
                String rol = rolClaim == null ? JwtUtil.ROL_POR_DEFECTO : rolClaim.toString();

                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        claims.getSubject(), null, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
                SecurityContextHolder.getContext().setAuthentication(auth);

                // Los controladores leen el id del usuario autenticado desde aqui.
                request.setAttribute("usuarioId", usuarioId);
                request.setAttribute("username", claims.getSubject());
                request.setAttribute("rol", rol);
            } catch (Exception e) {
                // Token invalido o expirado: la peticion sigue como anonima y
                // Spring Security responde 401 si la ruta exige autenticacion.
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
