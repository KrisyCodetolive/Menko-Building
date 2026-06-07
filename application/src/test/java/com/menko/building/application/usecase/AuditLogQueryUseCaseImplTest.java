package com.menko.building.application.usecase;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.port.in.AuditLogQueryUseCase.AuditFilter;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogQueryUseCaseImplTest {

    @Mock AuditLogRepositoryPort auditLogRepository;

    @InjectMocks AuditLogQueryUseCaseImpl sut;

    @Test
    void listAuditLogs_delegatesToRepository() {
        PageResult<AuditEntry> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(auditLogRepository.findAll(any(), any())).thenReturn(page);

        PageResult<AuditEntry> result = sut.listAuditLogs(
                new AuditFilter(null, null, null, null, null, null), PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
        verify(auditLogRepository).findAll(any(), any());
    }

    @Test
    void findLoginHistoryByUserId_delegatesToRepository() {
        PageResult<AuditEntry> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(auditLogRepository.findLoginHistoryByUserId(eq(1L), any())).thenReturn(page);

        PageResult<AuditEntry> result = sut.findLoginHistoryByUserId(1L, PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
        verify(auditLogRepository).findLoginHistoryByUserId(eq(1L), any());
    }
}
