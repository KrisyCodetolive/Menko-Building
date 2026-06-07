package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.port.out.ControleMateriauRepositoryPort;
import com.menko.building.domain.valueobject.ControleStatut;
import com.menko.building.infrastructure.persistence.entity.ControleMateriauEntity;
import com.menko.building.infrastructure.persistence.repository.ControleMateriauJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ControleMateriauRepositoryAdapter implements ControleMateriauRepositoryPort {

    private final ControleMateriauJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<ControleMateriau> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ControleMateriau> findByProjectId(Long projectId) {
        return jpaRepository.findByProjectIdOrderByDateControleDesc(projectId)
                .stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public ControleMateriau save(ControleMateriau controle) {
        ControleMateriauEntity entity;
        if (controle.getId() != null) {
            entity = jpaRepository.findById(controle.getId())
                    .orElseThrow(() -> new IllegalStateException("Contrôle introuvable : " + controle.getId()));
        } else {
            entity = new ControleMateriauEntity();
            entity.setCreatedAt(Instant.now());
        }
        entity.setProjectId(controle.getProjectId());
        entity.setMateriauId(controle.getMateriauId());
        entity.setControleurId(controle.getControleurId());
        entity.setTypeMateriau(controle.getTypeMateriau());
        entity.setDateControle(controle.getDateControle());
        entity.setObservations(controle.getObservations());
        entity.setStatut(controle.getStatut() != null ? controle.getStatut().name() : ControleStatut.EN_ATTENTE.name());
        entity.setUpdatedAt(Instant.now());
        return toDomain(jpaRepository.save(entity));
    }

    private ControleMateriau toDomain(ControleMateriauEntity e) {
        return ControleMateriau.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .materiauId(e.getMateriauId())
                .controleurId(e.getControleurId())
                .typeMateriau(e.getTypeMateriau())
                .dateControle(e.getDateControle())
                .observations(e.getObservations())
                .statut(e.getStatut() != null ? ControleStatut.valueOf(e.getStatut()) : null)
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
