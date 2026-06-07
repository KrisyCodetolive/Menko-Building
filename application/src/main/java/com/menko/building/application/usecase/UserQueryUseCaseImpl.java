package com.menko.building.application.usecase;

import com.menko.building.domain.exception.UserNotFoundException;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserQueryUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserQueryUseCaseImpl implements UserQueryUseCase {

    private final UserRepositoryPort     userRepository;
    private final AuditLogRepositoryPort auditLogRepository;

    @Override
    public User getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    public PageResult<User> listUsers(UserFilter filter, PageRequest pageRequest) {
        return userRepository.findAll(filter, pageRequest);
    }

    @Override
    public PageResult<AuditEntry> getUserLoginHistory(Long userId, PageRequest pageRequest) {
        userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return auditLogRepository.findLoginHistoryByUserId(userId, pageRequest);
    }
}
