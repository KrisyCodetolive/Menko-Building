package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder(toBuilder = true)
public class Webhook {

    private Long         id;
    private String       name;
    private String       url;
    private List<String> events;
    private String       secret;
    private boolean      active;
    private Long         createdBy;
    private Instant      createdAt;
    private Instant      updatedAt;

    public boolean subscribesTo(String eventType) {
        return events != null && events.contains(eventType);
    }
}
