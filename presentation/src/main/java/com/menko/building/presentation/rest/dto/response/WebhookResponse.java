package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WebhookResponse(
        Long         id,
        String       name,
        String       url,
        List<String> events,
        boolean      active,
        Long         createdBy,
        Instant      createdAt,
        Instant      updatedAt
) {}
