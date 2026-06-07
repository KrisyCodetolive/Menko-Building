package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;
import com.menko.building.domain.port.out.DQEVersionRepositoryPort;
import com.menko.building.domain.valueobject.Unite;
import com.menko.building.infrastructure.persistence.entity.DQEVersionEntity;
import com.menko.building.infrastructure.persistence.entity.LigneDQEEntity;
import com.menko.building.infrastructure.persistence.repository.DQEVersionJpaRepository;
import com.menko.building.infrastructure.persistence.repository.LigneDQEJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DQEVersionRepositoryAdapter implements DQEVersionRepositoryPort {

    private final DQEVersionJpaRepository dqeVersionJpaRepository;
    private final LigneDQEJpaRepository   ligneDQEJpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<DQEVersion> findById(Long id) {
        return dqeVersionJpaRepository.findById(id).map(this::toDomainFull);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DQEVersion> findCurrentByProjectId(Long projectId) {
        return dqeVersionJpaRepository.findCurrentByProjectId(projectId)
                .map(this::toDomainFull);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DQEVersion> findAllByProjectId(Long projectId) {
        return dqeVersionJpaRepository.findAllByProjectIdOrderByVersionNumberDesc(projectId)
                .stream().map(this::toDomainFull).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DQEVersion save(DQEVersion version) {
        DQEVersionEntity entity;
        if (version.getId() != null) {
            entity = dqeVersionJpaRepository.findById(version.getId())
                    .orElseThrow(() -> new IllegalStateException("DQEVersion introuvable pour sauvegarde : " + version.getId()));
        } else {
            entity = new DQEVersionEntity();
            entity.setCreatedAt(version.getCreatedAt() != null ? version.getCreatedAt() : Instant.now());
        }
        entity.setProjectId(version.getProjectId());
        entity.setVersionNumber(version.getVersionNumber());
        entity.setBudgetTotal(version.getBudgetTotal() != null ? version.getBudgetTotal() : BigDecimal.ZERO);
        entity.setNotes(version.getNotes());
        entity.setCurrent(version.isCurrent());
        entity.setCreatedByUserId(version.getCreatedByUserId());

        return toDomainFull(dqeVersionJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deactivatePreviousVersions(Long projectId) {
        dqeVersionJpaRepository.deactivateAllByProjectId(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public int getNextVersionNumber(Long projectId) {
        return dqeVersionJpaRepository.findMaxVersionNumber(projectId) + 1;
    }

    // ===== Mapping =====

    private DQEVersion toDomainFull(DQEVersionEntity e) {
        List<LigneDQE> lignes = ligneDQEJpaRepository.findByDqeVersionIdOrderByOrdreAsc(e.getId())
                .stream().map(this::ligneToDomain).collect(Collectors.toList());
        return DQEVersion.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .versionNumber(e.getVersionNumber())
                .budgetTotal(e.getBudgetTotal())
                .notes(e.getNotes())
                .isCurrent(e.isCurrent())
                .createdByUserId(e.getCreatedByUserId())
                .createdAt(e.getCreatedAt())
                .lignes(lignes)
                .build();
    }

    private LigneDQE ligneToDomain(LigneDQEEntity e) {
        return LigneDQE.builder()
                .id(e.getId())
                .dqeVersionId(e.getDqeVersionId())
                .projectId(e.getProjectId())
                .reference(e.getReference())
                .description(e.getDescription())
                .quantiteEstimee(e.getQuantiteEstimee())
                .unite(e.getUnite() != null ? Unite.valueOf(e.getUnite()) : null)
                .prixUnitaire(e.getPrixUnitaire())
                .coutTotal(e.getCoutTotal())
                .ordre(e.getOrdre())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
