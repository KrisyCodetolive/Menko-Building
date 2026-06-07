package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.ProjectAssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectAssignmentJpaRepository extends JpaRepository<ProjectAssignmentEntity, Long> {

    boolean existsByProject_IdAndUserId(Long projectId, Long userId);
}
