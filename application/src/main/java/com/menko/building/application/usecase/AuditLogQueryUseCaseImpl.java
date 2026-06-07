package com.menko.building.application.usecase;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.port.in.AuditLogQueryUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryUseCaseImpl implements AuditLogQueryUseCase {

    private final AuditLogRepositoryPort auditLogRepository;

    @Override
    public PageResult<AuditEntry> listAuditLogs(AuditFilter filter, PageRequest pageRequest) {
        return auditLogRepository.findAll(filter, pageRequest);
    }

    @Override
    public PageResult<AuditEntry> findLoginHistoryByUserId(Long userId, PageRequest pageRequest) {
        return auditLogRepository.findLoginHistoryByUserId(userId, pageRequest);
    }
}
