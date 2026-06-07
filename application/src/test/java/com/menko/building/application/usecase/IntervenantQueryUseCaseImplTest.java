package com.menko.building.application.usecase;

import com.menko.building.domain.exception.IntervenantNotFoundException;
import com.menko.building.domain.model.Intervenant;
import com.menko.building.domain.port.out.IntervenantRepositoryPort;
import com.menko.building.domain.valueobject.IntervenantRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IntervenantQueryUseCaseImplTest {

    @Mock IntervenantRepositoryPort intervenantRepository;

    @InjectMocks IntervenantQueryUseCaseImpl sut;

    private Intervenant buildIntervenant() {
        return Intervenant.builder()
                .id(1L).projectId(1L).firstName("Jean").lastName("Dupont")
                .role(IntervenantRole.CHEF_CHANTIER).company("BTP SA")
                .email("jean@btp.fr").phone("0600000000")
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void listByProject_delegatesToRepository() {
        when(intervenantRepository.findByProjectId(1L)).thenReturn(List.of(buildIntervenant()));

        List<Intervenant> result = sut.listByProject(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRole()).isEqualTo(IntervenantRole.CHEF_CHANTIER);
    }

    @Test
    void listByProject_emptyProject_returnsEmptyList() {
        when(intervenantRepository.findByProjectId(1L)).thenReturn(List.of());

        List<Intervenant> result = sut.listByProject(1L);

        assertThat(result).isEmpty();
    }

    @Test
    void getById_existing_returnsIntervenant() {
        when(intervenantRepository.findById(1L)).thenReturn(Optional.of(buildIntervenant()));

        Intervenant result = sut.getById(1L);

        assertThat(result.getFullName()).isEqualTo("Jean Dupont");
    }

    @Test
    void getById_notFound_throwsException() {
        when(intervenantRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getById(99L))
                .isInstanceOf(IntervenantNotFoundException.class);
    }
}
