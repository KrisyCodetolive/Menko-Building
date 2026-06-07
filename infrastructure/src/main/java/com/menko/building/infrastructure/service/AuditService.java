package com.menko.building.infrastructure.service;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.valueobject.UserId;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepositoryPort auditLogRepository;

    public void log(String action, String entityType, String entityId,
                    boolean success, String errorMessage) {
        try {
            AuditEntry entry = AuditEntry.builder()
                    .userId(resolveUserId())
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .ipAddress(resolveIp())
                    .userAgent(resolveUserAgent())
                    .success(success)
                    .errorMessage(errorMessage)
                    .createdAt(Instant.now())
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception e) {
            // L'audit ne doit jamais faire échouer l'opération métier
            log.warn("Échec enregistrement audit [{} / {}]: {}", action, entityType, e.getMessage());
        }
    }

    public void logSuccess(String action, String entityType, String entityId) {
        log(action, entityType, entityId, true, null);
    }

    public void logFailure(String action, String entityType, String entityId, String errorMessage) {
        log(action, entityType, entityId, false, errorMessage);
    }

    private UserId resolveUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        try {
            return new UserId(Long.parseLong(auth.getName()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String resolveIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest req = attrs.getRequest();
            String forwarded = req.getHeader("X-Forwarded-For");
            return (forwarded != null && !forwarded.isBlank())
                    ? forwarded.split(",")[0].trim()
                    : req.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveUserAgent() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            return attrs.getRequest().getHeader("User-Agent");
        } catch (Exception e) {
            return null;
        }
    }
}
