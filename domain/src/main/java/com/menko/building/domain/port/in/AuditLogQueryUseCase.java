package com.menko.building.domain.port.in;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.time.Instant;

public interface AuditLogQueryUseCase {

    record AuditFilter(
            Long    userId,
            String  entityType,
            String  action,
            Instant dateFrom,
            Instant dateTo,
            Boolean success
    ) {}

    PageResult<AuditEntry> listAuditLogs(AuditFilter filter, PageRequest pageRequest);

    PageResult<AuditEntry> findLoginHistoryByUserId(Long userId, PageRequest pageRequest);
}
