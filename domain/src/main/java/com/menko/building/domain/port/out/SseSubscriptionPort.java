package com.menko.building.domain.port.out;

/**
 * Port SSE — retourne Object pour rester sans dépendance spring-webmvc dans le domain.
 * Le controller cast le résultat en SseEmitter.
 */
public interface SseSubscriptionPort {

    Object subscribe(Long userId);

    void pushToUser(Long userId, Object event);
}
