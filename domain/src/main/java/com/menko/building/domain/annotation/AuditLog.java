package com.menko.building.domain.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marque une méthode de UseCase pour journalisation automatique dans audit_logs.
 * L'aspect {@code AuditAspect} (infrastructure) intercepte ces méthodes.
 *
 * @param entityIdArgIndex index de l'argument contenant l'ID de l'entité (0-based).
 *                         -1 (défaut) = tenter d'extraire depuis la valeur de retour (.getId()/.id()).
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {

    /** Action enregistrée (ex: "PROJECT_CREATED", "DEVIS_UPDATED"). */
    String action();

    /** Type d'entité concernée (ex: "Project", "Devis"). Vide = non renseigné. */
    String entityType() default "";

    int entityIdArgIndex() default -1;
}
