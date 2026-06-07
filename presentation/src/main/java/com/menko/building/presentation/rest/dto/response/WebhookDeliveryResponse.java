package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WebhookDeliveryResponse(
        Long    id,
        Long    webhookId,
        String  eventType,
        Integer responseStatus,
        String  responseBody,
        boolean success,
        int     attemptCount,
        Instant deliveredAt
) {}
