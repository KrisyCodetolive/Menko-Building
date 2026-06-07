package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.ProjectStatus;
import com.menko.building.infrastructure.persistence.entity.ProjectAssignmentEntity;
import com.menko.building.infrastructure.persistence.entity.ProjectEntity;
import com.menko.building.infrastructure.persistence.repository.ProjectAssignmentJpaRepository;
import com.menko.building.infrastructure.persistence.repository.ProjectJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ProjectRepositoryAdapter implements ProjectRepositoryPort {

    private final ProjectJpaRepository           projectJpaRepository;
    private final ProjectAssignmentJpaRepository assignmentJpaRepository;
    private final EntityManager                  entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<Project> findById(Long id) {
        return projectJpaRepository.findById(id).map(this::toDomainFull);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Project> findAll(ProjectQueryUseCase.ProjectFilter filter, PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<ProjectEntity> page;

        if (filter.assignedToUserId() != null) {
            page = projectJpaRepository.findAllForUser(
                    filter.assignedToUserId(),
                    blankToNull(filter.search()),
                    blankToNull(filter.status()),
                    pageable);
        } else {
            page = projectJpaRepository.findAllWithFilters(
                    blankToNull(filter.search()),
                    blankToNull(filter.status()),
                    pageable);
        }

        return PageResult.of(
                page.getContent().stream().map(this::toDomainSummary).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional
    public Project save(Project project) {
        ProjectEntity entity;

        if (project.getId() != null) {
            entity = projectJpaRepository.findById(project.getId())
                    .orElseThrow(() -> new IllegalStateException("Projet introuvable pour sauvegarde: " + project.getId()));
        } else {
            entity = new ProjectEntity();
            entity.setCreatedAt(project.getCreatedAt() != null ? project.getCreatedAt() : Instant.now());
        }

        entity.setProjectNumber(project.getProjectNumber());
        entity.setName(project.getName());
        entity.setClientName(project.getClientName());
        entity.setLocation(project.getLocation());
        entity.setDescription(project.getDescription());
        entity.setStatus(project.getStatus() != null ? project.getStatus().name() : ProjectStatus.ETUDE.name());
        entity.setStartDate(project.getStartDate());
        entity.setPlannedEndDate(project.getPlannedEndDate());
        entity.setActualEndDate(project.getActualEndDate());
        entity.setCreatedByUserId(project.getCreatedByUserId());
        entity.setUpdatedAt(project.getUpdatedAt() != null ? project.getUpdatedAt() : Instant.now());

        syncAssignments(entity, project.getAssignedUserIds());

        ProjectEntity saved = projectJpaRepository.save(entity);
        return toDomainFull(saved);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        projectJpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isUserAssigned(Long projectId, Long userId) {
        return assignmentJpaRepository.existsByProject_IdAndUserId(projectId, userId);
    }

    @Override
    @Transactional
    public String generateNextProjectNumber() {
        Number seq = (Number) entityManager
                .createNativeQuery("SELECT nextval('project_number_seq')")
                .getSingleResult();
        return String.format("PRJ-%d-%04d", Year.now().getValue(), seq.longValue());
    }

    // ===== Mapping helpers =====

    private void syncAssignments(ProjectEntity entity, Set<Long> requestedUserIds) {
        if (requestedUserIds == null) return;

        Set<Long> currentUserIds = entity.getAssignments().stream()
                .map(ProjectAssignmentEntity::getUserId)
                .collect(Collectors.toSet());

        // Add new assignments
        for (Long userId : requestedUserIds) {
            if (!currentUserIds.contains(userId)) {
                entity.getAssignments().add(
                        ProjectAssignmentEntity.builder()
                                .project(entity)
                                .userId(userId)
                                .assignedAt(Instant.now())
                                .build()
                );
            }
        }

        // Remove obsolete assignments (orphanRemoval handles DB deletion)
        entity.getAssignments().removeIf(a -> !requestedUserIds.contains(a.getUserId()));
    }

    private Project toDomainSummary(ProjectEntity e) {
        return Project.builder()
                .id(e.getId())
                .projectNumber(e.getProjectNumber())
                .name(e.getName())
                .clientName(e.getClientName())
                .location(e.getLocation())
                .description(e.getDescription())
                .status(e.getStatus() != null ? ProjectStatus.fromString(e.getStatus()) : null)
                .startDate(e.getStartDate())
                .plannedEndDate(e.getPlannedEndDate())
                .actualEndDate(e.getActualEndDate())
                .createdByUserId(e.getCreatedByUserId())
                .assignedUserIds(new HashSet<>())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private Project toDomainFull(ProjectEntity e) {
        Set<Long> assignedUserIds = e.getAssignments().stream()
                .map(ProjectAssignmentEntity::getUserId)
                .collect(Collectors.toSet());

        return Project.builder()
                .id(e.getId())
                .projectNumber(e.getProjectNumber())
                .name(e.getName())
                .clientName(e.getClientName())
                .location(e.getLocation())
                .description(e.getDescription())
                .status(e.getStatus() != null ? ProjectStatus.fromString(e.getStatus()) : null)
                .startDate(e.getStartDate())
                .plannedEndDate(e.getPlannedEndDate())
                .actualEndDate(e.getActualEndDate())
                .createdByUserId(e.getCreatedByUserId())
                .assignedUserIds(assignedUserIds)
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private org.springframework.data.domain.PageRequest toSpringPageable(PageRequest pr) {
        Sort sort = "asc".equalsIgnoreCase(pr.sortDirection())
                ? Sort.by(pr.sortBy()).ascending()
                : Sort.by(pr.sortBy()).descending();
        return org.springframework.data.domain.PageRequest.of(pr.page(), pr.size(), sort);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
