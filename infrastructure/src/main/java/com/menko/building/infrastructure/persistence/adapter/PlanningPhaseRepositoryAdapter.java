package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.PlanningPhase;
import com.menko.building.domain.port.out.PlanningPhaseRepositoryPort;
import com.menko.building.domain.valueobject.PhaseType;
import com.menko.building.infrastructure.persistence.entity.PlanningPhaseEntity;
import com.menko.building.infrastructure.persistence.repository.PlanningPhaseJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PlanningPhaseRepositoryAdapter implements PlanningPhaseRepositoryPort {

    private final PlanningPhaseJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<PlanningPhase> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanningPhase> findByProjectId(Long projectId) {
        return jpaRepository.findByProjectIdOrderByOrdreAsc(projectId)
                .stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public PlanningPhase save(PlanningPhase phase) {
        PlanningPhaseEntity entity;
        if (phase.getId() != null) {
            entity = jpaRepository.findById(phase.getId())
                    .orElseThrow(() -> new IllegalStateException("Phase introuvable : " + phase.getId()));
        } else {
            entity = new PlanningPhaseEntity();
            entity.setCreatedAt(Instant.now());
        }
        entity.setProjectId(phase.getProjectId());
        entity.setNom(phase.getNom());
        entity.setType(phase.getType() != null ? phase.getType().name() : PhaseType.CUSTOM.name());
        entity.setDateDebut(phase.getDateDebut());
        entity.setDateFinPrevue(phase.getDateFinPrevue());
        entity.setDateFinReelle(phase.getDateFinReelle());
        entity.setResponsableId(phase.getResponsableId());
        entity.setAvancement(phase.getAvancement());
        entity.setDescription(phase.getDescription());
        entity.setOrdre(phase.getOrdre());
        entity.setUpdatedAt(Instant.now());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private PlanningPhase toDomain(PlanningPhaseEntity e) {
        return PlanningPhase.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .nom(e.getNom())
                .type(e.getType() != null ? PhaseType.valueOf(e.getType()) : null)
                .dateDebut(e.getDateDebut())
                .dateFinPrevue(e.getDateFinPrevue())
                .dateFinReelle(e.getDateFinReelle())
                .responsableId(e.getResponsableId())
                .avancement(e.getAvancement())
                .description(e.getDescription())
                .ordre(e.getOrdre())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
