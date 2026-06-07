package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record IntervenantResponse(
        Long    id,
        Long    projectId,
        String  firstName,
        String  lastName,
        String  fullName,
        String  role,
        String  company,
        String  email,
        String  phone,
        Instant createdAt
) {}
