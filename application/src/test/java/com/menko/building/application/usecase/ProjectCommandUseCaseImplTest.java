package com.menko.building.application.usecase;

import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.exception.UserNotFoundException;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.ProjectCommandUseCase.CreateCommand;
import com.menko.building.domain.port.in.ProjectCommandUseCase.UpdateCommand;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.ProjectStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectCommandUseCaseImplTest {

    @Mock ProjectRepositoryPort projectRepository;
    @Mock UserRepositoryPort    userRepository;

    @InjectMocks ProjectCommandUseCaseImpl sut;

    private Project existingProject;

    @BeforeEach
    void setUp() {
        existingProject = Project.builder()
                .id(1L).projectNumber("PRJ-001").name("Chantier Alpha")
                .clientName("Client X").location("Paris").description("Desc")
                .status(ProjectStatus.ETUDE).assignedUserIds(new HashSet<>())
                .createdByUserId(1L).createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void createProject_validCommand_savesAndReturnsProject() {
        when(projectRepository.generateNextProjectNumber()).thenReturn("PRJ-001");
        when(projectRepository.save(any())).thenReturn(existingProject);

        CreateCommand cmd = new CreateCommand("Chantier Alpha", "Client X", "Paris",
                "Desc", LocalDate.now(), LocalDate.now().plusMonths(6), 1L);
        Project result = sut.createProject(cmd);

        assertThat(result.getProjectNumber()).isEqualTo("PRJ-001");
        assertThat(result.getStatus()).isEqualTo(ProjectStatus.ETUDE);
        verify(projectRepository).save(any());
    }

    @Test
    void updateProject_existingProject_updatesFields() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));
        Project updated = existingProject.toBuilder().name("Nouveau Nom").build();
        when(projectRepository.save(any())).thenReturn(updated);

        UpdateCommand cmd = new UpdateCommand(1L, "Nouveau Nom", null, null, null, null, null, null, null);
        Project result = sut.updateProject(cmd);

        assertThat(result.getName()).isEqualTo("Nouveau Nom");
    }

    @Test
    void updateProject_withStatusChange_updatesStatus() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));
        Project updated = existingProject.toBuilder().status(ProjectStatus.EN_COURS).build();
        when(projectRepository.save(any())).thenReturn(updated);

        UpdateCommand cmd = new UpdateCommand(1L, null, null, null, null, "EN_COURS", null, null, null);
        Project result = sut.updateProject(cmd);

        assertThat(result.getStatus()).isEqualTo(ProjectStatus.EN_COURS);
    }

    @Test
    void updateProject_notFound_throwsException() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateProject(
                new UpdateCommand(99L, null, null, null, null, null, null, null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void deleteProject_existing_deletesProject() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));

        sut.deleteProject(1L);

        verify(projectRepository).deleteById(1L);
    }

    @Test
    void deleteProject_notFound_throwsException() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteProject(99L))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void assignUser_validUserAndProject_addsUserToProject() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));
        when(userRepository.findById(5L)).thenReturn(Optional.of(mock(User.class)));
        when(projectRepository.isUserAssigned(1L, 5L)).thenReturn(false);
        when(projectRepository.save(any())).thenReturn(existingProject);

        sut.assignUser(1L, 5L);

        verify(projectRepository).save(argThat(p -> p.getAssignedUserIds().contains(5L)));
    }

    @Test
    void assignUser_alreadyAssigned_doesNotSaveAgain() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));
        when(userRepository.findById(5L)).thenReturn(Optional.of(mock(User.class)));
        when(projectRepository.isUserAssigned(1L, 5L)).thenReturn(true);

        sut.assignUser(1L, 5L);

        verify(projectRepository, never()).save(any());
    }

    @Test
    void assignUser_userNotFound_throwsException() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.assignUser(1L, 99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void unassignUser_removesUserFromProject() {
        Set<Long> assigned = new HashSet<>(Set.of(5L));
        Project withUser = existingProject.toBuilder().assignedUserIds(assigned).build();
        when(projectRepository.findById(1L)).thenReturn(Optional.of(withUser));
        when(projectRepository.save(any())).thenReturn(existingProject);

        sut.unassignUser(1L, 5L);

        verify(projectRepository).save(argThat(p -> !p.getAssignedUserIds().contains(5L)));
    }
}
