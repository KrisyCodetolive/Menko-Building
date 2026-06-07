package com.menko.building.infrastructure.notification;

import com.menko.building.domain.port.out.SseSubscriptionPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class SseEmitterManager implements SseSubscriptionPort {

    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    @Override
    public Object subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        emitters.put(userId, emitter);
        emitter.onCompletion(() -> emitters.remove(userId));
        emitter.onTimeout(() -> emitters.remove(userId));
        emitter.onError(e -> emitters.remove(userId));
        return emitter;
    }

    @Override
    public void pushToUser(Long userId, Object data) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event().name("notification").data(data));
            } catch (IOException e) {
                log.warn("SSE send failed for user {}, removing emitter", userId);
                emitters.remove(userId);
            }
        }
    }

    public void broadcast(Object data) {
        emitters.forEach((userId, emitter) -> pushToUser(userId, data));
    }
}
