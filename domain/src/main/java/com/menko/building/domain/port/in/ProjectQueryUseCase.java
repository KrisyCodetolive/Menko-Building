package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Project;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

public interface ProjectQueryUseCase {

    record ProjectFilter(String search, String status, Long assignedToUserId) {}

    PageResult<Project> listProjects(ProjectFilter filter, PageRequest pageRequest);

    Project getProjectById(Long id, Long requestingUserId, boolean restrictToAssigned);
}
