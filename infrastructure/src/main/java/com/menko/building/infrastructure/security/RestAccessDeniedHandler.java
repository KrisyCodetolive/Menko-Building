package com.menko.building.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Retourne un JSON ApiResponse-compatible pour les accès refusés (403).
 * Couvre le cas où l'utilisateur est authentifié mais n'a pas les permissions requises
 * (interception par ExceptionTranslationFilter, avant que @ControllerAdvice ne s'applique).
 */
@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {

        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code",    "ACCESS_DENIED");
        error.put("message", "Vous n'avez pas les permissions requises pour cette ressource.");
        error.put("path",    request.getRequestURI());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success",   false);
        body.put("error",     error);
        body.put("timestamp", Instant.now().toString());
        body.put("requestId", UUID.randomUUID().toString());

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }
}
