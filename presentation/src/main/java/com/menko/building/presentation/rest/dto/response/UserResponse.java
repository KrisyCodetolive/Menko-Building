package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        Long    id,
        String  email,
        String  firstName,
        String  lastName,
        String  fullName,
        String  role,
        boolean active,
        boolean locked,
        int     failedLoginCount,
        Instant lastLoginAt,
        Instant createdAt
) {}
