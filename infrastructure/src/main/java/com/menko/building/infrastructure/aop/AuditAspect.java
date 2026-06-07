package com.menko.building.infrastructure.aop;

import com.menko.building.domain.annotation.AuditLog;
import com.menko.building.infrastructure.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditAspect {

    private final AuditService auditService;

    @Around("@annotation(com.menko.building.domain.annotation.AuditLog)")
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method          method    = signature.getMethod();
        AuditLog        annotation = method.getAnnotation(AuditLog.class);

        String action     = annotation.action();
        String entityType = annotation.entityType();
        String entityId   = null;

        // Extraction de l'entityId depuis les arguments si l'index est spécifié
        int argIndex = annotation.entityIdArgIndex();
        if (argIndex >= 0) {
            Object[] args = joinPoint.getArgs();
            if (argIndex < args.length && args[argIndex] != null) {
                entityId = String.valueOf(args[argIndex]);
            }
        }

        try {
            Object result = joinPoint.proceed();

            // Extraction depuis la valeur de retour si entityId non encore résolu
            if (entityId == null) {
                entityId = extractIdFromResult(result);
            }

            auditService.logSuccess(action, entityType, entityId);
            return result;

        } catch (Throwable ex) {
            auditService.logFailure(action, entityType, entityId,
                    ex.getClass().getSimpleName() + ": " + ex.getMessage());
            throw ex;
        }
    }

    private String extractIdFromResult(Object result) {
        if (result == null) return null;
        try {
            // Records Java 21 : .id()
            try {
                Object id = result.getClass().getMethod("id").invoke(result);
                if (id != null) return String.valueOf(id);
            } catch (NoSuchMethodException ignored) {}

            // Entities classiques : .getId()
            try {
                Object id = result.getClass().getMethod("getId").invoke(result);
                if (id != null) return String.valueOf(id);
            } catch (NoSuchMethodException ignored) {}

        } catch (Exception e) {
            log.debug("Impossible d'extraire l'entityId du résultat: {}", e.getMessage());
        }
        return null;
    }
}
