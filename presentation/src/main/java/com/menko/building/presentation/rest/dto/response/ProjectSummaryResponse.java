package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProjectSummaryResponse(
        Long      id,
        String    projectNumber,
        String    name,
        String    clientName,
        String    location,
        String    status,
        LocalDate startDate,
        LocalDate plannedEndDate,
        Instant   createdAt
) {}
