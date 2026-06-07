package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.AuditLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface AuditLogJpaRepository
        extends JpaRepository<AuditLogEntity, Long>, JpaSpecificationExecutor<AuditLogEntity> {

    Page<AuditLogEntity> findByUserIdAndActionIn(Long userId, List<String> actions, Pageable pageable);
}
