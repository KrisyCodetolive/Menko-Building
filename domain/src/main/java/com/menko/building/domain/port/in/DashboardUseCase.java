package com.menko.building.domain.port.in;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface DashboardUseCase {

    record KpiDto(
            long projetsEnCours,
            long projetsTermines,
            long projetsEnEtude,
            BigDecimal budgetTotalEngage,
            long documentsTotal,
            long devisEnAttente,
            long facturesImpayees,
            long livraisonsPlanifiees
    ) {}

    record MateriauAlerteDto(
            Long id, String reference, String description,
            BigDecimal quantiteRestante, BigDecimal seuilAlerte, Long projectId
    ) {}

    record PhaseRetardDto(
            Long id, String nom, LocalDate dateFinPrevue,
            int avancement, Long projectId
    ) {}

    record DevisEnAttenteDto(
            Long id, String numero, BigDecimal montant, java.time.Instant createdAt
    ) {}

    record LivraisonPlanifieeDto(
            Long id, String numero, LocalDate datePrevue, String fournisseurNom
    ) {}

    record AlertesDto(
            List<MateriauAlerteDto>    materiaux,
            List<PhaseRetardDto>       phasesEnRetard,
            List<DevisEnAttenteDto>    devisNonValides,
            List<LivraisonPlanifieeDto> livraisonsPlanifiees
    ) {}

    record AvancementProjetDto(
            Long projectId, String nomProjet,
            int avancementGlobal, int nombrePhases,
            int phasesTerminees, int phasesEnRetard
    ) {}

    KpiDto getKpis();

    AlertesDto getAlertes();

    AvancementProjetDto getAvancementProjet(Long projectId);
}
