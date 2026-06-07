package com.menko.building.application.usecase;

import com.menko.building.domain.exception.FournisseurNotFoundException;
import com.menko.building.domain.model.Fournisseur;
import com.menko.building.domain.port.in.FournisseurCommandUseCase.CreateFournisseurCommand;
import com.menko.building.domain.port.in.FournisseurCommandUseCase.UpdateFournisseurCommand;
import com.menko.building.domain.port.out.FournisseurRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FournisseurUseCaseImplTest {

    @Mock FournisseurRepositoryPort fournisseurRepository;

    @InjectMocks FournisseurUseCaseImpl sut;

    private Fournisseur existingFournisseur;

    @BeforeEach
    void setUp() {
        existingFournisseur = Fournisseur.builder()
                .id(1L).nom("Beton SA").siret("12345678901234")
                .email("contact@beton.fr").telephone("0102030405")
                .adresse("1 rue du Béton, Paris").notes("Fournisseur fiable")
                .active(true).createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void createFournisseur_validCommand_savesAndReturns() {
        when(fournisseurRepository.save(any())).thenReturn(existingFournisseur);

        CreateFournisseurCommand cmd = new CreateFournisseurCommand(
                "Beton SA", "12345678901234", "contact@beton.fr",
                "0102030405", "1 rue du Béton, Paris", "Fournisseur fiable");
        Fournisseur result = sut.createFournisseur(cmd);

        assertThat(result.isActive()).isTrue();
        assertThat(result.getNom()).isEqualTo("Beton SA");
        verify(fournisseurRepository).save(any());
    }

    @Test
    void updateFournisseur_existing_updatesAllFields() {
        when(fournisseurRepository.findById(1L)).thenReturn(Optional.of(existingFournisseur));
        Fournisseur updated = existingFournisseur.toBuilder().nom("Nouveau Nom").build();
        when(fournisseurRepository.save(any())).thenReturn(updated);

        UpdateFournisseurCommand cmd = new UpdateFournisseurCommand(
                1L, "Nouveau Nom", "12345678901234", "contact@beton.fr",
                "0102030405", "Paris", "Nouveau fournisseur", true);
        Fournisseur result = sut.updateFournisseur(cmd);

        assertThat(result.getNom()).isEqualTo("Nouveau Nom");
    }

    @Test
    void updateFournisseur_notFound_throwsException() {
        when(fournisseurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateFournisseur(
                new UpdateFournisseurCommand(99L, "X", null, null, null, null, null, true)))
                .isInstanceOf(FournisseurNotFoundException.class);
    }

    @Test
    void deleteFournisseur_existing_deletesFromRepository() {
        when(fournisseurRepository.findById(1L)).thenReturn(Optional.of(existingFournisseur));

        sut.deleteFournisseur(1L);

        verify(fournisseurRepository).deleteById(1L);
    }

    @Test
    void deleteFournisseur_notFound_throwsException() {
        when(fournisseurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteFournisseur(99L))
                .isInstanceOf(FournisseurNotFoundException.class);
    }

    @Test
    void getFournisseur_existing_returns() {
        when(fournisseurRepository.findById(1L)).thenReturn(Optional.of(existingFournisseur));

        Fournisseur result = sut.getFournisseur(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getFournisseur_notFound_throwsException() {
        when(fournisseurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getFournisseur(99L))
                .isInstanceOf(FournisseurNotFoundException.class);
    }

    @Test
    void listFournisseurs_delegatesToRepository() {
        PageResult<Fournisseur> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(fournisseurRepository.findAll(any(), any(), any())).thenReturn(page);

        PageResult<Fournisseur> result = sut.listFournisseurs("beton", true, PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }
}
