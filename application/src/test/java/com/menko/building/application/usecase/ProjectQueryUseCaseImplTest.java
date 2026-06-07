package com.menko.building.application.usecase;

import com.menko.building.domain.exception.AccessDeniedException;
import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectQueryUseCase.ProjectFilter;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.ProjectStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectQueryUseCaseImplTest {

    @Mock ProjectRepositoryPort projectRepository;

    @InjectMocks ProjectQueryUseCaseImpl sut;

    private Project project;

    @BeforeEach
    void setUp() {
        project = Project.builder()
                .id(1L).projectNumber("PRJ-001").name("Test").clientName("Client")
                .status(ProjectStatus.EN_COURS).assignedUserIds(Set.of(1L, 2L))
                .createdByUserId(1L).createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void listProjects_delegatesToRepository() {
        PageResult<Project> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(projectRepository.findAll(any(), any())).thenReturn(page);

        PageResult<Project> result = sut.listProjects(new ProjectFilter(null, null, null), PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void getProjectById_noRestriction_returnsProject() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));

        Project result = sut.getProjectById(1L, 99L, false);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getProjectById_withRestriction_assignedUser_returnsProject() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));

        Project result = sut.getProjectById(1L, 1L, true);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getProjectById_withRestriction_unassignedUser_throwsAccessDenied() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> sut.getProjectById(1L, 99L, true))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getProjectById_notFound_throwsException() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getProjectById(99L, 1L, false))
                .isInstanceOf(ProjectNotFoundException.class);
    }
}
