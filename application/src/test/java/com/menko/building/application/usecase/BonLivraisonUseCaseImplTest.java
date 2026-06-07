package com.menko.building.application.usecase;

import com.menko.building.domain.exception.BonLivraisonNotFoundException;
import com.menko.building.domain.exception.BonLivraisonWorkflowException;
import com.menko.building.domain.exception.LigneLivraisonNotFoundException;
import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.port.in.BonLivraisonCommandUseCase;
import com.menko.building.domain.port.out.BonLivraisonRepositoryPort;
import com.menko.building.domain.port.out.MateriauRepositoryPort;
import com.menko.building.domain.valueobject.StatutLivraison;
import com.menko.building.domain.valueobject.Unite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BonLivraisonUseCaseImplTest {

    @Mock BonLivraisonRepositoryPort bonRepository;
    @Mock MateriauRepositoryPort     materiauRepository;

    @InjectMocks BonLivraisonUseCaseImpl sut;

    private static final Long BON_ID     = 1L;
    private static final Long PROJECT_ID = 10L;

    // ===== createBonLivraison =====

    @Test
    void createBonLivraison_success_setsPlanifieeStatut() {
        when(bonRepository.generateNumero()).thenReturn("BL-001");
        when(bonRepository.save(any())).thenAnswer(inv -> {
            BonLivraison b = inv.getArgument(0);
            return b.toBuilder().id(BON_ID).build();
        });

        BonLivraison result = sut.createBonLivraison(new BonLivraisonCommandUseCase.CreateBonLivraisonCommand(
                PROJECT_ID, 5L, LocalDate.now().plusDays(7), "Livraison béton", 1L
        ));

        assertThat(result.getId()).isEqualTo(BON_ID);
        assertThat(result.getStatut()).isEqualTo(StatutLivraison.PLANIFIEE);
        assertThat(result.getNumero()).isEqualTo("BL-001");
    }

    // ===== updateBonLivraison =====

    @Test
    void updateBonLivraison_planifiee_success() {
        BonLivraison existing = buildBon(StatutLivraison.PLANIFIEE);
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(existing));
        when(bonRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BonLivraison result = sut.updateBonLivraison(new BonLivraisonCommandUseCase.UpdateBonLivraisonCommand(
                BON_ID, 6L, LocalDate.now().plusDays(10), "Modifié"
        ));

        assertThat(result.getFournisseurId()).isEqualTo(6L);
        assertThat(result.getNotes()).isEqualTo("Modifié");
    }

    @Test
    void updateBonLivraison_notPlanifiee_throwsWorkflowException() {
        BonLivraison livree = buildBon(StatutLivraison.LIVREE);
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(livree));

        assertThatThrownBy(() -> sut.updateBonLivraison(new BonLivraisonCommandUseCase.UpdateBonLivraisonCommand(
                BON_ID, 6L, LocalDate.now(), "Notes"
        ))).isInstanceOf(BonLivraisonWorkflowException.class);
    }

    // ===== changeStatut =====

    @Test
    void changeStatut_planifieeToLivree_updatesStockForLignesWithRecus() {
        BonLivraison planifie = buildBon(StatutLivraison.PLANIFIEE);
        LigneBonLivraison ligne = LigneBonLivraison.builder()
                .id(10L).bonLivraisonId(BON_ID).materiauId(20L)
                .referenceMateriau("MAT-001").description("Béton")
                .quantite(new BigDecimal("50")).unite(Unite.M3)
                .quantiteRecue(new BigDecimal("50"))
                .createdAt(Instant.now()).build();
        Materiau materiau = Materiau.builder()
                .id(20L).projectId(PROJECT_ID).reference("MAT-001").description("Béton")
                .quantiteDeclaree(new BigDecimal("200")).quantiteRestante(new BigDecimal("100"))
                .unite(Unite.M3).createdAt(Instant.now()).updatedAt(Instant.now()).build();

        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(planifie));
        when(bonRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bonRepository.findLignesByBonId(BON_ID)).thenReturn(List.of(ligne));
        when(materiauRepository.findById(20L)).thenReturn(Optional.of(materiau));
        when(materiauRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        sut.changeStatut(new BonLivraisonCommandUseCase.ChangeStatutCommand(
                BON_ID, StatutLivraison.LIVREE, LocalDate.now()
        ));

        verify(materiauRepository).save(argThat(m ->
                m.getQuantiteRestante().compareTo(new BigDecimal("150")) == 0 // 100 + 50
        ));
    }

    @Test
    void changeStatut_invalidTransition_throwsWorkflowException() {
        BonLivraison livree = buildBon(StatutLivraison.LIVREE);
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(livree));

        assertThatThrownBy(() -> sut.changeStatut(new BonLivraisonCommandUseCase.ChangeStatutCommand(
                BON_ID, StatutLivraison.PLANIFIEE, null
        ))).isInstanceOf(BonLivraisonWorkflowException.class);
    }

    // ===== deleteBonLivraison =====

    @Test
    void deleteBonLivraison_planifiee_success() {
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(buildBon(StatutLivraison.PLANIFIEE)));

        sut.deleteBonLivraison(BON_ID);

        verify(bonRepository).deleteById(BON_ID);
    }

    @Test
    void deleteBonLivraison_notPlanifiee_throwsWorkflowException() {
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(buildBon(StatutLivraison.LIVREE)));

        assertThatThrownBy(() -> sut.deleteBonLivraison(BON_ID))
                .isInstanceOf(BonLivraisonWorkflowException.class);

        verify(bonRepository, never()).deleteById(any());
    }

    @Test
    void deleteBonLivraison_notFound_throwsBonLivraisonNotFound() {
        when(bonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteBonLivraison(99L))
                .isInstanceOf(BonLivraisonNotFoundException.class);
    }

    // ===== addLigne =====

    @Test
    void addLigne_notPlanifiee_throwsWorkflowException() {
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(buildBon(StatutLivraison.LIVREE)));

        assertThatThrownBy(() -> sut.addLigne(new BonLivraisonCommandUseCase.AddLigneCommand(
                BON_ID, 20L, "MAT-001", "Béton",
                new BigDecimal("10"), Unite.M3, null
        ))).isInstanceOf(BonLivraisonWorkflowException.class);
    }

    // ===== deleteLigne =====

    @Test
    void deleteLigne_ligneNotInBon_throwsLigneLivraisonNotFound() {
        BonLivraison planifie = buildBon(StatutLivraison.PLANIFIEE);
        when(bonRepository.findById(BON_ID)).thenReturn(Optional.of(planifie));
        when(bonRepository.findLignesByBonId(BON_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> sut.deleteLigne(BON_ID, 999L))
                .isInstanceOf(LigneLivraisonNotFoundException.class);
    }

    // ===== Helper =====

    private BonLivraison buildBon(StatutLivraison statut) {
        return BonLivraison.builder()
                .id(BON_ID).projectId(PROJECT_ID).fournisseurId(5L)
                .numero("BL-001").dateLivraisonPrevue(LocalDate.now().plusDays(7))
                .statut(statut).notes("RAS").createdBy(1L)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
