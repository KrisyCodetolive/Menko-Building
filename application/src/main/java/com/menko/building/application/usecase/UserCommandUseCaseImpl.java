package com.menko.building.application.usecase;

import com.menko.building.domain.annotation.AuditLog;
import com.menko.building.domain.exception.*;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserCommandUseCase;
import com.menko.building.domain.port.out.*;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.RoleName;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class UserCommandUseCaseImpl implements UserCommandUseCase {

    private final UserRepositoryPort         userRepository;
    private final RoleRepositoryPort         roleRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final PasswordHashPort           passwordHash;

    @Override
    @AuditLog(action = "USER_CREATED", entityType = "User")
    public User createUser(CreateCommand command) {
        Email email = new Email(command.email());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email.value());
        }

        validatePasswordStrength(command.password());

        Role role = findRole(command.roleName());

        User user = User.builder()
                .email(email)
                .passwordHash(passwordHash.encode(command.password()))
                .firstName(command.firstName())
                .lastName(command.lastName())
                .role(role)
                .active(true)
                .failedLoginCount(0)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        return userRepository.save(user);
    }

    @Override
    @AuditLog(action = "USER_UPDATED", entityType = "User")
    public User updateUser(UpdateCommand command) {
        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new UserNotFoundException(command.userId()));

        User.UserBuilder builder = user.toBuilder().updatedAt(Instant.now());

        if (command.firstName() != null) {
            builder.firstName(command.firstName());
        }
        if (command.lastName() != null) {
            builder.lastName(command.lastName());
        }
        if (command.roleName() != null) {
            builder.role(findRole(command.roleName()));
        }
        if (command.active() != null) {
            builder.active(command.active());
        }

        return userRepository.save(builder.build());
    }

    @Override
    @AuditLog(action = "USER_DEACTIVATED", entityType = "User", entityIdArgIndex = 0)
    public void deactivateUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        userRepository.save(user.toBuilder().active(false).updatedAt(Instant.now()).build());
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    @Override
    @AuditLog(action = "USER_UNLOCKED", entityType = "User", entityIdArgIndex = 0)
    public void unlockUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        userRepository.save(user.resetLoginFailures().toBuilder().updatedAt(Instant.now()).build());
    }

    private Role findRole(String roleNameStr) {
        RoleName roleName;
        try {
            roleName = RoleName.fromString(roleNameStr);
        } catch (IllegalArgumentException e) {
            throw new RoleNotFoundException(roleNameStr);
        }
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException(roleNameStr));
    }

    private void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            throw new InvalidPasswordException("Le mot de passe doit contenir au moins 8 caractères");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new InvalidPasswordException("Le mot de passe doit contenir au moins une majuscule");
        }
        if (!password.matches(".*[0-9].*")) {
            throw new InvalidPasswordException("Le mot de passe doit contenir au moins un chiffre");
        }
    }
}
