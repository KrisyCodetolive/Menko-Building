package com.menko.building.application.usecase;

import com.menko.building.domain.exception.IntervenantNotFoundException;
import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.model.Intervenant;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.IntervenantCommandUseCase.CreateCommand;
import com.menko.building.domain.port.out.IntervenantRepositoryPort;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.valueobject.IntervenantRole;
import com.menko.building.domain.valueobject.ProjectStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IntervenantCommandUseCaseImplTest {

    @Mock IntervenantRepositoryPort intervenantRepository;
    @Mock ProjectRepositoryPort     projectRepository;

    @InjectMocks IntervenantCommandUseCaseImpl sut;

    private Project existingProject;
    private Intervenant existingIntervenant;

    @BeforeEach
    void setUp() {
        existingProject = Project.builder()
                .id(1L).projectNumber("PRJ-001").name("Test").clientName("Client")
                .status(ProjectStatus.EN_COURS).assignedUserIds(new HashSet<>())
                .createdByUserId(1L).createdAt(Instant.now()).updatedAt(Instant.now()).build();

        existingIntervenant = Intervenant.builder()
                .id(1L).projectId(1L).firstName("Jean").lastName("Dupont")
                .role(IntervenantRole.CHEF_CHANTIER).company("BTP SA")
                .email("jean@btp.fr").phone("0600000000")
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void createIntervenant_validCommand_savesIntervenant() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));
        when(intervenantRepository.save(any())).thenReturn(existingIntervenant);

        CreateCommand cmd = new CreateCommand(1L, "Jean", "Dupont",
                "CHEF_CHANTIER", "BTP SA", "jean@btp.fr", "0600000000");
        Intervenant result = sut.createIntervenant(cmd);

        assertThat(result.getRole()).isEqualTo(IntervenantRole.CHEF_CHANTIER);
        assertThat(result.getFirstName()).isEqualTo("Jean");
        verify(intervenantRepository).save(any());
    }

    @Test
    void createIntervenant_projectNotFound_throwsException() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.createIntervenant(
                new CreateCommand(99L, "X", "Y", "AUTRE", null, null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void createIntervenant_invalidRole_throwsException() {
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existingProject));

        assertThatThrownBy(() -> sut.createIntervenant(
                new CreateCommand(1L, "X", "Y", "ROLE_INVALIDE", null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteIntervenant_existing_deletesFromRepository() {
        when(intervenantRepository.findById(1L)).thenReturn(Optional.of(existingIntervenant));

        sut.deleteIntervenant(1L);

        verify(intervenantRepository).deleteById(1L);
    }

    @Test
    void deleteIntervenant_notFound_throwsException() {
        when(intervenantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteIntervenant(99L))
                .isInstanceOf(IntervenantNotFoundException.class);
    }
}
