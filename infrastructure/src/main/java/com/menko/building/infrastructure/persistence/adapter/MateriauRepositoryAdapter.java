package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.port.out.MateriauRepositoryPort;
import com.menko.building.domain.valueobject.Unite;
import com.menko.building.infrastructure.persistence.entity.MateriauEntity;
import com.menko.building.infrastructure.persistence.repository.MateriauJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MateriauRepositoryAdapter implements MateriauRepositoryPort {

    private final MateriauJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Materiau> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Materiau> findByProjectId(Long projectId) {
        return jpaRepository.findByProjectIdOrderByReferenceAsc(projectId)
                .stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public Materiau save(Materiau materiau) {
        MateriauEntity entity;
        if (materiau.getId() != null) {
            entity = jpaRepository.findById(materiau.getId())
                    .orElseThrow(() -> new IllegalStateException("Matériau introuvable : " + materiau.getId()));
        } else {
            entity = new MateriauEntity();
            entity.setCreatedAt(Instant.now());
        }
        entity.setProjectId(materiau.getProjectId());
        entity.setReference(materiau.getReference());
        entity.setDescription(materiau.getDescription());
        entity.setQuantiteDeclaree(materiau.getQuantiteDeclaree());
        entity.setQuantiteRestante(materiau.getQuantiteRestante());
        entity.setUnite(materiau.getUnite() != null ? materiau.getUnite().name() : Unite.U.name());
        entity.setSeuilAlerte(materiau.getSeuilAlerte());
        entity.setUpdatedAt(Instant.now());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private Materiau toDomain(MateriauEntity e) {
        return Materiau.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .reference(e.getReference())
                .description(e.getDescription())
                .quantiteDeclaree(e.getQuantiteDeclaree())
                .quantiteRestante(e.getQuantiteRestante())
                .unite(e.getUnite() != null ? Unite.valueOf(e.getUnite()) : null)
                .seuilAlerte(e.getSeuilAlerte())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
