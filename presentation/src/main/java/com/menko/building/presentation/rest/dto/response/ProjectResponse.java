package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProjectResponse(
        Long        id,
        String      projectNumber,
        String      name,
        String      clientName,
        String      location,
        String      description,
        String      status,
        LocalDate   startDate,
        LocalDate   plannedEndDate,
        LocalDate   actualEndDate,
        Long        createdByUserId,
        Set<Long>   assignedUserIds,
        int         assignedUsersCount,
        Instant     createdAt,
        Instant     updatedAt
) {}
