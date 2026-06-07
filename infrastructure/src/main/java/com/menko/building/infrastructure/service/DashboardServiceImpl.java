package com.menko.building.infrastructure.service;

import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.port.in.DashboardUseCase;
import com.menko.building.infrastructure.config.CacheConfig;
import com.menko.building.infrastructure.persistence.entity.*;
import com.menko.building.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardUseCase {

    private final ProjectJpaRepository       projectRepo;
    private final DevisJpaRepository         devisRepo;
    private final FactureJpaRepository       factureRepo;
    private final BonLivraisonJpaRepository  bonLivraisonRepo;
    private final DocumentJpaRepository      documentRepo;
    private final MateriauJpaRepository      materiauRepo;
    private final PlanningPhaseJpaRepository planningRepo;
    private final FournisseurJpaRepository   fournisseurRepo;

    @Override
    @Cacheable(CacheConfig.KPI_CACHE)
    public KpiDto getKpis() {
        long enCours  = projectRepo.countByStatus("EN_COURS");
        long termines = projectRepo.countByStatus("TERMINE");
        long enEtude  = projectRepo.countByStatus("ETUDE");
        BigDecimal budget = devisRepo.sumMontantTtcByStatut("VALIDE");
        long docs     = documentRepo.count();
        long devisAtt = devisRepo.countByStatut("ENVOYE");
        long factImp  = factureRepo.countByStatutPaiementIn(List.of("ATTENTE", "PARTIEL"));
        long livrPlan = bonLivraisonRepo.countByStatut("PLANIFIEE");

        return new KpiDto(enCours, termines, enEtude,
                budget != null ? budget : BigDecimal.ZERO,
                docs, devisAtt, factImp, livrPlan);
    }

    @Override
    @Cacheable(CacheConfig.ALERTES_CACHE)
    public AlertesDto getAlertes() {
        List<MateriauAlerteDto> materiaux = materiauRepo.findMateriauEnAlerte().stream()
                .map(m -> new MateriauAlerteDto(
                        m.getId(), m.getReference(), m.getDescription(),
                        m.getQuantiteRestante(), m.getSeuilAlerte(), m.getProjectId()))
                .toList();

        List<PhaseRetardDto> phases = planningRepo.findPhasesEnRetard(LocalDate.now()).stream()
                .map(p -> new PhaseRetardDto(
                        p.getId(), p.getNom(), p.getDateFinPrevue(),
                        p.getAvancement(), p.getProjectId()))
                .toList();

        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        List<DevisEnAttenteDto> devis = devisRepo
                .findByStatutAndCreatedAtBefore("ENVOYE", sevenDaysAgo).stream()
                .map(d -> new DevisEnAttenteDto(
                        d.getId(), d.getDevisNumber(), d.getMontantTtc(), d.getCreatedAt()))
                .toList();

        // Corrige le N+1 : 1 requête pour les livraisons + 1 requête batch pour tous les fournisseurs
        List<BonLivraisonEntity> bons =
                bonLivraisonRepo.findByStatutOrderByDateLivraisonPrevueAsc("PLANIFIEE");
        Map<Long, String> fournisseurNoms = fetchFournisseurNoms(bons);
        List<LivraisonPlanifieeDto> livraisons = bons.stream()
                .map(b -> new LivraisonPlanifieeDto(
                        b.getId(), b.getNumero(), b.getDateLivraisonPrevue(),
                        fournisseurNoms.getOrDefault(b.getFournisseurId(), "Inconnu")))
                .toList();

        return new AlertesDto(materiaux, phases, devis, livraisons);
    }

    @Override
    @Cacheable(value = CacheConfig.AVANCEMENT_CACHE, key = "#projectId")
    public AvancementProjetDto getAvancementProjet(Long projectId) {
        ProjectEntity project = projectRepo.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        List<PlanningPhaseEntity> phases = planningRepo.findByProjectIdOrderByOrdreAsc(projectId);
        if (phases.isEmpty()) {
            return new AvancementProjetDto(projectId, project.getName(), 0, 0, 0, 0);
        }

        int avancementGlobal = (int) phases.stream()
                .mapToInt(PlanningPhaseEntity::getAvancement)
                .average()
                .orElse(0);

        long terminees = phases.stream().filter(p -> p.getAvancement() == 100).count();
        long enRetard  = phases.stream()
                .filter(p -> p.getAvancement() < 100
                        && p.getDateFinPrevue() != null
                        && LocalDate.now().isAfter(p.getDateFinPrevue()))
                .count();

        return new AvancementProjetDto(
                projectId, project.getName(),
                avancementGlobal, phases.size(),
                (int) terminees, (int) enRetard);
    }

    private Map<Long, String> fetchFournisseurNoms(List<BonLivraisonEntity> bons) {
        if (bons.isEmpty()) return Map.of();
        Set<Long> ids = bons.stream()
                .map(BonLivraisonEntity::getFournisseurId)
                .collect(Collectors.toSet());
        return fournisseurRepo.findAllById(ids).stream()
                .collect(Collectors.toMap(FournisseurEntity::getId, FournisseurEntity::getNom));
    }
}
