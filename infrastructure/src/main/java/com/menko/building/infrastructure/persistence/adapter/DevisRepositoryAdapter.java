package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Devis;
import com.menko.building.domain.port.in.DevisQueryUseCase;
import com.menko.building.domain.port.out.DevisRepositoryPort;
import com.menko.building.domain.valueobject.DevisStatus;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.infrastructure.persistence.entity.DevisEntity;
import com.menko.building.infrastructure.persistence.repository.DevisJpaRepository;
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
public class DevisRepositoryAdapter implements DevisRepositoryPort {

    private final DevisJpaRepository devisJpaRepository;
    private final EntityManager      entityManager;

    @Override
    @Transactional(readOnly = true)
    public Optional<Devis> findById(Long id) {
        return devisJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Devis> findAll(DevisQueryUseCase.DevisFilter filter, PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<DevisEntity> page = devisJpaRepository.findAllWithFilters(
                filter.projectId(),
                blankToNull(filter.statut()),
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
    public Devis save(Devis devis) {
        DevisEntity entity;
        if (devis.getId() != null) {
            entity = devisJpaRepository.findById(devis.getId())
                    .orElseThrow(() -> new IllegalStateException("Devis introuvable pour sauvegarde : " + devis.getId()));
        } else {
            entity = new DevisEntity();
            entity.setCreatedAt(devis.getCreatedAt() != null ? devis.getCreatedAt() : Instant.now());
        }
        entity.setDevisNumber(devis.getDevisNumber());
        entity.setProjectId(devis.getProjectId());
        entity.setClientName(devis.getClientName());
        entity.setDescription(devis.getDescription());
        entity.setMontantHt(devis.getMontantHt());
        entity.setTauxTva(devis.getTauxTva());
        entity.setMontantTtc(devis.getMontantTtc());
        entity.setStatut(devis.getStatut() != null ? devis.getStatut().name() : DevisStatus.BROUILLON.name());
        entity.setCreatedByUserId(devis.getCreatedByUserId());
        entity.setUpdatedAt(Instant.now());

        return toDomain(devisJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        devisJpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return devisJpaRepository.existsById(id);
    }

    @Override
    @Transactional
    public String generateNextDevisNumber() {
        Number seq = (Number) entityManager
                .createNativeQuery("SELECT nextval('devis_number_seq')")
                .getSingleResult();
        return String.format("DEV-%d-%04d", Year.now().getValue(), seq.longValue());
    }

    // ===== Mapping =====

    private Devis toDomain(DevisEntity e) {
        return Devis.builder()
                .id(e.getId())
                .devisNumber(e.getDevisNumber())
                .projectId(e.getProjectId())
                .clientName(e.getClientName())
                .description(e.getDescription())
                .montantHt(e.getMontantHt())
                .tauxTva(e.getTauxTva())
                .montantTtc(e.getMontantTtc())
                .statut(e.getStatut() != null ? DevisStatus.valueOf(e.getStatut()) : null)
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
