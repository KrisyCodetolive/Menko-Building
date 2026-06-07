package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Paiement;
import com.menko.building.domain.port.out.PaiementRepositoryPort;
import com.menko.building.infrastructure.persistence.entity.PaiementEntity;
import com.menko.building.infrastructure.persistence.repository.PaiementJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PaiementRepositoryAdapter implements PaiementRepositoryPort {

    private final PaiementJpaRepository paiementJpaRepository;

    @Override
    @Transactional
    public Paiement save(Paiement paiement) {
        PaiementEntity entity = PaiementEntity.builder()
                .id(paiement.getId())
                .factureId(paiement.getFactureId())
                .montant(paiement.getMontant())
                .datePaiement(paiement.getDatePaiement())
                .reference(paiement.getReference())
                .createdByUserId(paiement.getCreatedByUserId())
                .createdAt(paiement.getCreatedAt() != null ? paiement.getCreatedAt() : Instant.now())
                .build();
        return toDomain(paiementJpaRepository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Paiement> findByFactureId(Long factureId) {
        return paiementJpaRepository.findByFactureIdOrderByDatePaiementDesc(factureId)
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal sumMontantByFactureId(Long factureId) {
        BigDecimal result = paiementJpaRepository.sumMontantByFactureId(factureId);
        return result != null ? result : BigDecimal.ZERO;
    }

    // ===== Mapping =====

    private Paiement toDomain(PaiementEntity e) {
        return Paiement.builder()
                .id(e.getId())
                .factureId(e.getFactureId())
                .montant(e.getMontant())
                .datePaiement(e.getDatePaiement())
                .reference(e.getReference())
                .createdByUserId(e.getCreatedByUserId())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
