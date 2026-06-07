package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Facture;
import com.menko.building.domain.port.in.FactureQueryUseCase;
import com.menko.building.domain.port.out.FactureRepositoryPort;
import com.menko.building.domain.valueobject.FactureStatus;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.infrastructure.persistence.entity.FactureEntity;
import com.menko.building.infrastructure.persistence.repository.FactureJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class FactureRepositoryAdapter implements FactureRepositoryPort {

    private final FactureJpaRepository factureJpaRepository;
    private final EntityManager        entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<Facture> findById(Long id) {
        return factureJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Facture> findAll(FactureQueryUseCase.FactureFilter filter, PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<FactureEntity> page = factureJpaRepository.findAllWithFilters(
                filter.projectId(),
                filter.devisId(),
                blankToNull(filter.statutPaiement()),
                pageable
        );
        return PageResult.of(
                page.getContent().stream().map(this::toDomain).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional
    public Facture save(Facture facture) {
        FactureEntity entity;
        if (facture.getId() != null) {
            entity = factureJpaRepository.findById(facture.getId())
                    .orElseThrow(() -> new IllegalStateException("Facture introuvable pour sauvegarde : " + facture.getId()));
        } else {
            entity = new FactureEntity();
            entity.setCreatedAt(facture.getCreatedAt() != null ? facture.getCreatedAt() : Instant.now());
        }
        entity.setFactureNumber(facture.getFactureNumber());
        entity.setDevisId(facture.getDevisId());
        entity.setProjectId(facture.getProjectId());
        entity.setMontantHt(facture.getMontantHt());
        entity.setTauxTva(facture.getTauxTva());
        entity.setMontantTtc(facture.getMontantTtc());
        entity.setStatutPaiement(facture.getStatutPaiement() != null
                ? facture.getStatutPaiement().name()
                : FactureStatus.ATTENTE.name());
        entity.setCreatedByUserId(facture.getCreatedByUserId());
        entity.setUpdatedAt(Instant.now());

        return toDomain(factureJpaRepository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByDevisId(Long devisId) {
        return factureJpaRepository.existsByDevisId(devisId);
    }

    @Override
    @Transactional
    public String generateNextFactureNumber() {
        Number seq = (Number) entityManager
                .createNativeQuery("SELECT nextval('facture_number_seq')")
                .getSingleResult();
        return String.format("FAC-%d-%04d", Year.now().getValue(), seq.longValue());
    }

    // ===== Mapping =====

    private Facture toDomain(FactureEntity e) {
        return Facture.builder()
                .id(e.getId())
                .factureNumber(e.getFactureNumber())
                .devisId(e.getDevisId())
                .projectId(e.getProjectId())
                .montantHt(e.getMontantHt())
                .tauxTva(e.getTauxTva())
                .montantTtc(e.getMontantTtc())
                .statutPaiement(e.getStatutPaiement() != null ? FactureStatus.valueOf(e.getStatutPaiement()) : null)
                .createdByUserId(e.getCreatedByUserId())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private org.springframework.data.domain.PageRequest toSpringPageable(PageRequest pr) {
        Sort sort = "asc".equalsIgnoreCase(pr.sortDirection())
                ? Sort.by(pr.sortBy()).ascending()
                : Sort.by(pr.sortBy()).descending();
        return org.springframework.data.domain.PageRequest.of(pr.page(), pr.size(), sort);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
