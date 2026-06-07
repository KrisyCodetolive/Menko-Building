package com.menko.building.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Retourne un JSON ApiResponse-compatible pour les requêtes non authentifiées (401).
 * Nécessaire pour les APIs REST stateless — évite la réponse HTML par défaut de Spring Security.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code",    "UNAUTHORIZED");
        error.put("message", "Authentification requise. Veuillez fournir un token JWT valide.");
        error.put("path",    request.getRequestURI());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success",   false);
        body.put("error",     error);
        body.put("timestamp", Instant.now().toString());
        body.put("requestId", UUID.randomUUID().toString());

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }
}
