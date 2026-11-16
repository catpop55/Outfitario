package com.outfitario.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Set;

/**
 * Comprueba el estado de la cuenta en CADA petición con token (el JWT dura 15 minutos y no se puede revocar):
 *  - Cuenta borrada, suspendida o sin verificar → 401, aunque el token aún no haya caducado.
 *  - Cuenta pendiente de baja → solo puede ver su perfil, exportar sus datos, cancelar la baja y cerrar sesión (403).
 * Cuesta una consulta por el índice único de public_id por petición.
 *
 * No es un @Component a propósito: Spring Boot lo registraría también como filtro global, fuera de la cadena
 * de seguridad. Se crea en SecurityConfig y va justo después de validar el token.
 */
public class AccountStatusFilter extends OncePerRequestFilter {

    /** Lo que puede hacer una cuenta pendiente de baja (además de /auth, que nunca se bloquea). */
    private static final Set<String> ALLOWED_WHILE_PENDING_DELETION = Set.of(
            "GET /api/v1/me", "POST /api/v1/me/export", "POST /api/v1/me/cancel-deletion");

    private static final List<String> ALWAYS_ALLOWED_PREFIXES = List.of("/api/v1/auth/", "/api/v1/catalog/", "/api/v1/legal/");

    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    public AccountStatusFilter(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!(auth instanceof JwtAuthenticationToken jwt) || ALWAYS_ALLOWED_PREFIXES.stream().anyMatch(path::startsWith)) {
            chain.doFilter(request, response);
            return;
        }

        List<String> status = jdbc.queryForList("SELECT status FROM users WHERE public_id = ?", String.class, jwt.getName());
        String current = status.isEmpty() ? null : status.getFirst();
        if ("ACTIVE".equals(current)) {
            chain.doFilter(request, response);
        } else if ("PENDING_DELETION".equals(current)) {
            if (ALLOWED_WHILE_PENDING_DELETION.contains(request.getMethod() + " " + path)) {
                chain.doFilter(request, response);
            } else {
                reject(response, HttpStatus.FORBIDDEN, "account-pending-deletion", "account.pendingDeletion");
            }
        } else {
            SecurityContextHolder.clearContext();
            reject(response, HttpStatus.UNAUTHORIZED, "invalid-credentials", "auth.sessionEnded");
        }
    }

    /** Mismo formato RFC 9457 que GlobalExceptionHandler (aquí no llega: el filtro va antes de los controladores). */
    private void reject(HttpServletResponse response, HttpStatus status, String type, String messageKey) throws IOException {
        ProblemDetail pd = ProblemDetail.forStatus(status);
        pd.setType(URI.create("urn:outfitario:problem:" + type));
        pd.setTitle(status.getReasonPhrase());
        pd.setProperty("messageKey", messageKey);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getOutputStream().write(json.writeValueAsBytes(pd));
    }
}
