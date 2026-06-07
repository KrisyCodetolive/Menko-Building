package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Project;
import com.menko.building.presentation.rest.dto.response.ProjectResponse;
import com.menko.building.presentation.rest.dto.response.ProjectSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjectDtoMapper {

    @Mapping(target = "status",             expression = "java(project.getStatus() != null ? project.getStatus().name() : null)")
    @Mapping(target = "assignedUsersCount", expression = "java(project.getAssignedUserIds() != null ? project.getAssignedUserIds().size() : 0)")
    ProjectResponse toResponse(Project project);

    @Mapping(target = "status", expression = "java(project.getStatus() != null ? project.getStatus().name() : null)")
    ProjectSummaryResponse toSummaryResponse(Project project);
}
