package com.menko.building.application.usecase;

import com.menko.building.domain.exception.AccessDeniedException;
import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectQueryUseCaseImpl implements ProjectQueryUseCase {

    private final ProjectRepositoryPort projectRepository;

    @Override
    public PageResult<Project> listProjects(ProjectFilter filter, PageRequest pageRequest) {
        return projectRepository.findAll(filter, pageRequest);
    }

    @Override
    public Project getProjectById(Long id, Long requestingUserId, boolean restrictToAssigned) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException(id));

        if (restrictToAssigned && !project.getAssignedUserIds().contains(requestingUserId)) {
            throw new AccessDeniedException("Vous n'êtes pas affecté à ce projet");
        }

        return project;
    }
}
