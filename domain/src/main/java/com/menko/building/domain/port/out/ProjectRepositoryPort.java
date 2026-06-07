package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.Optional;

public interface ProjectRepositoryPort {

    Optional<Project> findById(Long id);

    PageResult<Project> findAll(ProjectQueryUseCase.ProjectFilter filter, PageRequest pageRequest);

    Project save(Project project);

    void deleteById(Long id);

    boolean isUserAssigned(Long projectId, Long userId);

    String generateNextProjectNumber();
}
