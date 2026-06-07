package com.menko.building.domain.port.out;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.port.in.AuditLogQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

public interface AuditLogRepositoryPort {

    void save(AuditEntry entry);

    PageResult<AuditEntry> findAll(AuditLogQueryUseCase.AuditFilter filter, PageRequest pageRequest);

    PageResult<AuditEntry> findLoginHistoryByUserId(Long userId, PageRequest pageRequest);
}
