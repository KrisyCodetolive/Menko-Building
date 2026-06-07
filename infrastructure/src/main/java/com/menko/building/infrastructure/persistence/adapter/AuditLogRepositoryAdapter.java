package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.port.in.AuditLogQueryUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.UserId;
import com.menko.building.infrastructure.persistence.entity.AuditLogEntity;
import com.menko.building.infrastructure.persistence.repository.AuditLogJpaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AuditLogRepositoryAdapter implements AuditLogRepositoryPort {

    private final AuditLogJpaRepository auditLogJpaRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(AuditEntry entry) {
        auditLogJpaRepository.save(toEntity(entry));
    }

    @Override
    public PageResult<AuditEntry> findAll(AuditLogQueryUseCase.AuditFilter filter, PageRequest pageRequest) {
        Specification<AuditLogEntity> spec    = buildSpec(filter);
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<AuditLogEntity> page             = auditLogJpaRepository.findAll(spec, pageable);
        return PageResult.of(
                page.getContent().stream().map(this::toDomain).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    @Override
    public PageResult<AuditEntry> findLoginHistoryByUserId(Long userId, PageRequest pageRequest) {
        List<String> loginActions = List.of("LOGIN", "LOGIN_FAILED");
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<AuditLogEntity> page = auditLogJpaRepository.findByUserIdAndActionIn(userId, loginActions, pageable);
        return PageResult.of(
                page.getContent().stream().map(this::toDomain).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    private Specification<AuditLogEntity> buildSpec(AuditLogQueryUseCase.AuditFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.userId() != null) {
                predicates.add(cb.equal(root.get("userId"), filter.userId()));
            }
            if (filter.entityType() != null && !filter.entityType().isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), filter.entityType()));
            }
            if (filter.action() != null && !filter.action().isBlank()) {
                predicates.add(cb.equal(root.get("action"), filter.action().toUpperCase()));
            }
            if (filter.dateFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.dateFrom()));
            }
            if (filter.dateTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.dateTo()));
            }
            if (filter.success() != null) {
                predicates.add(cb.equal(root.get("success"), filter.success()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private org.springframework.data.domain.PageRequest toSpringPageable(PageRequest pageRequest) {
        Sort sort = "asc".equalsIgnoreCase(pageRequest.sortDirection())
                ? Sort.by(pageRequest.sortBy()).ascending()
                : Sort.by(pageRequest.sortBy()).descending();
        return org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(), sort);
    }

    private AuditEntry toDomain(AuditLogEntity e) {
        return AuditEntry.builder()
                .id(e.getId())
                .userId(e.getUserId() != null ? new UserId(e.getUserId()) : null)
                .action(e.getAction())
                .entityType(e.getEntityType())
                .entityId(e.getEntityId())
                .oldValue(e.getOldValue())
                .newValue(e.getNewValue())
                .ipAddress(e.getIpAddress())
                .userAgent(e.getUserAgent())
                .success(e.isSuccess())
                .errorMessage(e.getErrorMessage())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private AuditLogEntity toEntity(AuditEntry e) {
        return AuditLogEntity.builder()
                .id(e.getId())
                .userId(e.getUserId() != null ? e.getUserId().value() : null)
                .action(e.getAction())
                .entityType(e.getEntityType())
                .entityId(e.getEntityId())
                .oldValue(e.getOldValue())
                .newValue(e.getNewValue())
                .ipAddress(e.getIpAddress())
                .userAgent(e.getUserAgent())
                .success(e.isSuccess())
                .errorMessage(e.getErrorMessage())
                .createdAt(e.getCreatedAt() != null ? e.getCreatedAt() : Instant.now())
                .build();
    }
}
