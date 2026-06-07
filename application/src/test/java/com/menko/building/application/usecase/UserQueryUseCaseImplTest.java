package com.menko.building.application.usecase;

import com.menko.building.domain.exception.UserNotFoundException;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserQueryUseCase.UserFilter;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserQueryUseCaseImplTest {

    @Mock UserRepositoryPort     userRepository;
    @Mock AuditLogRepositoryPort auditLogRepository;

    @InjectMocks UserQueryUseCaseImpl sut;

    private User existingUser;

    @BeforeEach
    void setUp() {
        Role role = Role.builder().id(1L).name("ADMIN").permissions(Collections.emptySet()).build();
        existingUser = User.builder()
                .id(1L).email(new Email("user@menko.com")).passwordHash("hash")
                .firstName("Test").lastName("User").role(role)
                .active(true).failedLoginCount(0).createdAt(Instant.now()).build();
    }

    @Test
    void getCurrentUser_existingUser_returnsUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        User result = sut.getCurrentUser(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getCurrentUser_notFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getCurrentUser(99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void getUserById_existingUser_returnsUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        User result = sut.getUserById(1L);

        assertThat(result.getFirstName()).isEqualTo("Test");
    }

    @Test
    void getUserById_notFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getUserById(99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void listUsers_delegatesToRepository() {
        PageResult<User> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(userRepository.findAll(any(), any())).thenReturn(page);

        PageResult<User> result = sut.listUsers(new UserFilter(null, null), PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void getUserLoginHistory_existingUser_returnsHistory() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        PageResult<AuditEntry> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(auditLogRepository.findLoginHistoryByUserId(eq(1L), any())).thenReturn(page);

        PageResult<AuditEntry> result = sut.getUserLoginHistory(1L, PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void getUserLoginHistory_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getUserLoginHistory(99L, PageRequest.of(0, 20)))
                .isInstanceOf(UserNotFoundException.class);
    }
}
