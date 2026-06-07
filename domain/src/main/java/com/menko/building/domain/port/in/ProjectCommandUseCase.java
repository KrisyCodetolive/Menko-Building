package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Project;

import java.time.LocalDate;

public interface ProjectCommandUseCase {

    record CreateCommand(
            String    name,
            String    clientName,
            String    location,
            String    description,
            LocalDate startDate,
            LocalDate plannedEndDate,
            Long      createdByUserId
    ) {}

    record UpdateCommand(
            Long      projectId,
            String    name,
            String    clientName,
            String    location,
            String    description,
            String    status,
            LocalDate startDate,
            LocalDate plannedEndDate,
            LocalDate actualEndDate
    ) {}

    Project createProject(CreateCommand command);

    Project updateProject(UpdateCommand command);

    void deleteProject(Long projectId);

    void assignUser(Long projectId, Long userId);

    void unassignUser(Long projectId, Long userId);
}
