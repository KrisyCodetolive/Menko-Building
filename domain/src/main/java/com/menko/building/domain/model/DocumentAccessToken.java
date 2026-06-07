package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class DocumentAccessToken {

    private Long    id;
    private Long    documentId;
    private String  tokenHash;
    private Instant expiresAt;
    private boolean used;
    private Instant createdAt;
}
