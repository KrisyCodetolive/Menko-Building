package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Intervenant;
import com.menko.building.domain.port.out.IntervenantRepositoryPort;
import com.menko.building.domain.valueobject.IntervenantRole;
import com.menko.building.infrastructure.persistence.entity.IntervenantEntity;
import com.menko.building.infrastructure.persistence.repository.IntervenantJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class IntervenantRepositoryAdapter implements IntervenantRepositoryPort {

    private final IntervenantJpaRepository intervenantJpaRepository;

    @Override
    public List<Intervenant> findByProjectId(Long projectId) {
        return intervenantJpaRepository.findByProjectId(projectId)
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public Optional<Intervenant> findById(Long id) {
        return intervenantJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Intervenant save(Intervenant intervenant) {
        return toDomain(intervenantJpaRepository.save(toEntity(intervenant)));
    }

    @Override
    public void deleteById(Long id) {
        intervenantJpaRepository.deleteById(id);
    }

    private Intervenant toDomain(IntervenantEntity e) {
        return Intervenant.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .firstName(e.getFirstName())
                .lastName(e.getLastName())
                .role(e.getRole() != null ? IntervenantRole.fromString(e.getRole()) : null)
                .company(e.getCompany())
                .email(e.getEmail())
                .phone(e.getPhone())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private IntervenantEntity toEntity(Intervenant i) {
        return IntervenantEntity.builder()
                .id(i.getId())
                .projectId(i.getProjectId())
                .firstName(i.getFirstName())
                .lastName(i.getLastName())
                .role(i.getRole() != null ? i.getRole().name() : null)
                .company(i.getCompany())
                .email(i.getEmail())
                .phone(i.getPhone())
                .createdAt(i.getCreatedAt())
                .updatedAt(i.getUpdatedAt())
                .build();
    }
}
