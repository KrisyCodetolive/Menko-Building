package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class WebhookDelivery {

    private Long    id;
    private Long    webhookId;
    private String  eventType;
    private String  payload;
    private Integer responseStatus;
    private String  responseBody;
    private boolean success;
    private int     attemptCount;
    private Instant deliveredAt;
}
