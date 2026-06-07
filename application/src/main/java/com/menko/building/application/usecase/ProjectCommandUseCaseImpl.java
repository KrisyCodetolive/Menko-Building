package com.menko.building.application.usecase;

import com.menko.building.domain.annotation.AuditLog;
import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.exception.UserNotFoundException;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectCommandUseCase;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.ProjectStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class ProjectCommandUseCaseImpl implements ProjectCommandUseCase {

    private final ProjectRepositoryPort projectRepository;
    private final UserRepositoryPort    userRepository;

    @Override
    @AuditLog(action = "PROJECT_CREATED", entityType = "Project")
    public Project createProject(CreateCommand command) {
        String projectNumber = projectRepository.generateNextProjectNumber();

        Project project = Project.builder()
                .projectNumber(projectNumber)
                .name(command.name())
                .clientName(command.clientName())
                .location(command.location())
                .description(command.description())
                .status(ProjectStatus.ETUDE)
                .startDate(command.startDate())
                .plannedEndDate(command.plannedEndDate())
                .createdByUserId(command.createdByUserId())
                .assignedUserIds(new HashSet<>())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        return projectRepository.save(project);
    }

    @Override
    @AuditLog(action = "PROJECT_UPDATED", entityType = "Project")
    public Project updateProject(UpdateCommand command) {
        Project existing = projectRepository.findById(command.projectId())
                .orElseThrow(() -> new ProjectNotFoundException(command.projectId()));

        ProjectStatus status = command.status() != null
                ? ProjectStatus.fromString(command.status())
                : existing.getStatus();

        Project updated = existing.toBuilder()
                .name(command.name()               != null ? command.name()               : existing.getName())
                .clientName(command.clientName()   != null ? command.clientName()         : existing.getClientName())
                .location(command.location()       != null ? command.location()           : existing.getLocation())
                .description(command.description() != null ? command.description()        : existing.getDescription())
                .status(status)
                .startDate(command.startDate()             != null ? command.startDate()       : existing.getStartDate())
                .plannedEndDate(command.plannedEndDate()   != null ? command.plannedEndDate()  : existing.getPlannedEndDate())
                .actualEndDate(command.actualEndDate()     != null ? command.actualEndDate()   : existing.getActualEndDate())
                .updatedAt(Instant.now())
                .build();

        return projectRepository.save(updated);
    }

    @Override
    @AuditLog(action = "PROJECT_DELETED", entityType = "Project", entityIdArgIndex = 0)
    public void deleteProject(Long projectId) {
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        projectRepository.deleteById(projectId);
    }

    @Override
    @AuditLog(action = "PROJECT_USER_ASSIGNED", entityType = "Project", entityIdArgIndex = 0)
    public void assignUser(Long projectId, Long userId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (!projectRepository.isUserAssigned(projectId, userId)) {
            Set<Long> updated = new HashSet<>(project.getAssignedUserIds());
            updated.add(userId);
            projectRepository.save(project.toBuilder()
                    .assignedUserIds(updated)
                    .updatedAt(Instant.now())
                    .build());
        }
    }

    @Override
    @AuditLog(action = "PROJECT_USER_UNASSIGNED", entityType = "Project", entityIdArgIndex = 0)
    public void unassignUser(Long projectId, Long userId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        Set<Long> updated = new HashSet<>(project.getAssignedUserIds());
        updated.remove(userId);
        projectRepository.save(project.toBuilder()
                .assignedUserIds(updated)
                .updatedAt(Instant.now())
                .build());
    }
}
