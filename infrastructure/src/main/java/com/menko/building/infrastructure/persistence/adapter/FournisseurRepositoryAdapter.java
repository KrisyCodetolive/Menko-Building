package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Fournisseur;
import com.menko.building.domain.port.out.FournisseurRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.infrastructure.persistence.entity.FournisseurEntity;
import com.menko.building.infrastructure.persistence.repository.FournisseurJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FournisseurRepositoryAdapter implements FournisseurRepositoryPort {

    private final FournisseurJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Fournisseur> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Fournisseur> findBySiret(String siret) {
        return jpaRepository.findBySiret(siret).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Fournisseur> findAll(String search, Boolean activeOnly, PageRequest domainPage) {
        org.springframework.data.domain.PageRequest pageable = org.springframework.data.domain.PageRequest.of(
                domainPage.page(), domainPage.size(), Sort.by("nom").ascending());
        Page<FournisseurEntity> page = jpaRepository.search(
                (search != null && !search.isBlank()) ? search : null,
                activeOnly,
                pageable);
        return new PageResult<>(
                page.getContent().stream().map(this::toDomain).toList(),
                page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(),
                page.isFirst(), page.isLast());
    }

    @Override
    @Transactional
    public Fournisseur save(Fournisseur fournisseur) {
        FournisseurEntity entity;
        if (fournisseur.getId() != null) {
            entity = jpaRepository.findById(fournisseur.getId())
                    .orElseThrow(() -> new IllegalStateException("Fournisseur introuvable : " + fournisseur.getId()));
        } else {
            entity = new FournisseurEntity();
            entity.setCreatedAt(Instant.now());
            entity.setActive(true);
        }
        entity.setNom(fournisseur.getNom());
        entity.setSiret(fournisseur.getSiret());
        entity.setEmail(fournisseur.getEmail());
        entity.setTelephone(fournisseur.getTelephone());
        entity.setAdresse(fournisseur.getAdresse());
        entity.setNotes(fournisseur.getNotes());
        entity.setActive(fournisseur.isActive());
        entity.setUpdatedAt(Instant.now());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private Fournisseur toDomain(FournisseurEntity e) {
        return Fournisseur.builder()
                .id(e.getId())
                .nom(e.getNom())
                .siret(e.getSiret())
                .email(e.getEmail())
                .telephone(e.getTelephone())
                .adresse(e.getAdresse())
                .notes(e.getNotes())
                .active(e.isActive())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
