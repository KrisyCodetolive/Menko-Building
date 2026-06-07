package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.LigneDQE;
import com.menko.building.domain.port.out.LigneDQERepositoryPort;
import com.menko.building.domain.valueobject.Unite;
import com.menko.building.infrastructure.persistence.entity.LigneDQEEntity;
import com.menko.building.infrastructure.persistence.repository.LigneDQEJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LigneDQERepositoryAdapter implements LigneDQERepositoryPort {

    private final LigneDQEJpaRepository ligneDQEJpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<LigneDQE> findById(Long id) {
        return ligneDQEJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LigneDQE> findByDQEVersionId(Long dqeVersionId) {
        return ligneDQEJpaRepository.findByDqeVersionIdOrderByOrdreAsc(dqeVersionId)
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LigneDQE save(LigneDQE ligne) {
        LigneDQEEntity entity;
        if (ligne.getId() != null) {
            entity = ligneDQEJpaRepository.findById(ligne.getId())
                    .orElseThrow(() -> new IllegalStateException("LigneDQE introuvable pour sauvegarde : " + ligne.getId()));
        } else {
            entity = new LigneDQEEntity();
            entity.setCreatedAt(ligne.getCreatedAt() != null ? ligne.getCreatedAt() : Instant.now());
        }
        entity.setDqeVersionId(ligne.getDqeVersionId());
        entity.setProjectId(ligne.getProjectId());
        entity.setReference(ligne.getReference());
        entity.setDescription(ligne.getDescription());
        entity.setQuantiteEstimee(ligne.getQuantiteEstimee());
        entity.setUnite(ligne.getUnite() != null ? ligne.getUnite().name() : null);
        entity.setPrixUnitaire(ligne.getPrixUnitaire());
        entity.setCoutTotal(ligne.getCoutTotal());
        entity.setOrdre(ligne.getOrdre());
        entity.setUpdatedAt(Instant.now());

        return toDomain(ligneDQEJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        ligneDQEJpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return ligneDQEJpaRepository.existsById(id);
    }

    // ===== Mapping =====

    private LigneDQE toDomain(LigneDQEEntity e) {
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
