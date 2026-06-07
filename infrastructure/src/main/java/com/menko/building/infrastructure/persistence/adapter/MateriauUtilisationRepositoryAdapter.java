package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.MateriauUtilisation;
import com.menko.building.domain.port.out.MateriauUtilisationRepositoryPort;
import com.menko.building.infrastructure.persistence.entity.MateriauUtilisationEntity;
import com.menko.building.infrastructure.persistence.repository.MateriauUtilisationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MateriauUtilisationRepositoryAdapter implements MateriauUtilisationRepositoryPort {

    private final MateriauUtilisationJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<MateriauUtilisation> findByMateriauId(Long materiauId) {
        return jpaRepository.findByMateriauIdOrderByDateUtilisationDesc(materiauId)
                .stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal sumQuantiteByMateriauId(Long materiauId) {
        return jpaRepository.sumQuantiteByMateriauId(materiauId);
    }

    @Override
    @Transactional
    public MateriauUtilisation save(MateriauUtilisation utilisation) {
        MateriauUtilisationEntity entity = MateriauUtilisationEntity.builder()
                .materiauId(utilisation.getMateriauId())
                .quantite(utilisation.getQuantite())
                .dateUtilisation(utilisation.getDateUtilisation())
                .notes(utilisation.getNotes())
                .enregistrePar(utilisation.getEnregistrePar())
                .createdAt(Instant.now())
                .build();
        return toDomain(jpaRepository.save(entity));
    }

    private MateriauUtilisation toDomain(MateriauUtilisationEntity e) {
        return MateriauUtilisation.builder()
                .id(e.getId())
                .materiauId(e.getMateriauId())
                .quantite(e.getQuantite())
                .dateUtilisation(e.getDateUtilisation())
                .notes(e.getNotes())
                .enregistrePar(e.getEnregistrePar())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
