package com.menko.building.application.usecase;

import com.menko.building.domain.exception.*;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserCommandUseCase;
import com.menko.building.domain.port.out.*;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.RoleName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserCommandUseCaseImplTest {

    @Mock UserRepositoryPort         userRepository;
    @Mock RoleRepositoryPort         roleRepository;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock PasswordHashPort           passwordHash;

    @InjectMocks UserCommandUseCaseImpl sut;

    private Role chefRole;

    @BeforeEach
    void setUp() {
        chefRole = Role.builder()
                .id(3L).name("CHEF_CHANTIER").permissions(Collections.emptySet()).build();
    }

    // ===== createUser =====

    @Test
    void createUser_success_returnsPersistedUser() {
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(roleRepository.findByName(RoleName.CHEF_CHANTIER)).thenReturn(Optional.of(chefRole));
        when(passwordHash.encode(any())).thenReturn("$2b$hashed");
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return u.toBuilder().id(42L).build();
        });

        User result = sut.createUser(new UserCommandUseCase.CreateCommand(
                "new@menko.com", "Test@1234", "Jean", "Dupont", "CHEF_CHANTIER"
        ));

        assertThat(result.getId()).isEqualTo(42L);
        assertThat(result.getEmail().value()).isEqualTo("new@menko.com");
        assertThat(result.getFirstName()).isEqualTo("Jean");
        assertThat(result.isActive()).isTrue();
        assertThat(result.getFailedLoginCount()).isZero();
        verify(passwordHash).encode("Test@1234");
    }

    @Test
    void createUser_emailAlreadyExists_throwsConflict() {
        when(userRepository.existsByEmail(new Email("dup@menko.com"))).thenReturn(true);

        assertThatThrownBy(() -> sut.createUser(new UserCommandUseCase.CreateCommand(
                "dup@menko.com", "Test@1234", "Jean", "Dupont", "CHEF_CHANTIER"
        ))).isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_passwordTooShort_throwsInvalidPassword() {
        when(userRepository.existsByEmail(any())).thenReturn(false);

        assertThatThrownBy(() -> sut.createUser(new UserCommandUseCase.CreateCommand(
                "new@menko.com", "Sh0rt", "Jean", "Dupont", "CHEF_CHANTIER"
        ))).isInstanceOf(InvalidPasswordException.class)
                .hasMessageContaining("8 caractères");
    }

    @Test
    void createUser_passwordNoUppercase_throwsInvalidPassword() {
        when(userRepository.existsByEmail(any())).thenReturn(false);

        assertThatThrownBy(() -> sut.createUser(new UserCommandUseCase.CreateCommand(
                "new@menko.com", "nouppercase1234", "Jean", "Dupont", "CHEF_CHANTIER"
        ))).isInstanceOf(InvalidPasswordException.class)
                .hasMessageContaining("majuscule");
    }

    @Test
    void createUser_passwordNoDigit_throwsInvalidPassword() {
        when(userRepository.existsByEmail(any())).thenReturn(false);

        assertThatThrownBy(() -> sut.createUser(new UserCommandUseCase.CreateCommand(
                "new@menko.com", "NoDigitHere!", "Jean", "Dupont", "CHEF_CHANTIER"
        ))).isInstanceOf(InvalidPasswordException.class)
                .hasMessageContaining("chiffre");
    }

    @Test
    void createUser_unknownRole_throwsRoleNotFound() {
        when(userRepository.existsByEmail(any())).thenReturn(false);

        assertThatThrownBy(() -> sut.createUser(new UserCommandUseCase.CreateCommand(
                "new@menko.com", "Test@1234", "Jean", "Dupont", "ROLE_INEXISTANT"
        ))).isInstanceOf(RoleNotFoundException.class);

        verify(userRepository, never()).save(any());
    }

    // ===== deactivateUser =====

    @Test
    void deactivateUser_success_deactivatesAndRevokesTokens() {
        User user = buildUser(1L, true, 0);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        sut.deactivateUser(1L);

        verify(userRepository).save(argThat(u -> !u.isActive()));
        verify(refreshTokenRepository).revokeAllByUserId(1L);
    }

    @Test
    void deactivateUser_notFound_throwsUserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deactivateUser(99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    // ===== unlockUser =====

    @Test
    void unlockUser_success_resetsFailedCountAndClearsLock() {
        User locked = buildUser(1L, true, 5).lockUntil(Instant.now().plusSeconds(3600));
        when(userRepository.findById(1L)).thenReturn(Optional.of(locked));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        sut.unlockUser(1L);

        verify(userRepository).save(argThat(u ->
                u.getFailedLoginCount() == 0 && u.getLockedUntil() == null
        ));
    }

    @Test
    void unlockUser_notFound_throwsUserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.unlockUser(99L))
                .isInstanceOf(UserNotFoundException.class);
    }

    // ===== updateUser =====

    @Test
    void updateUser_notFound_throwsUserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateUser(new UserCommandUseCase.UpdateCommand(
                99L, "Jean", "Dupont", "CHEF_CHANTIER", true
        ))).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void updateUser_success_updatesFields() {
        User user = buildUser(1L, true, 0);
        Role newRole = Role.builder().id(2L).name("RESPONSABLE_PROJET").permissions(Collections.emptySet()).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(roleRepository.findByName(RoleName.RESPONSABLE_PROJET)).thenReturn(Optional.of(newRole));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = sut.updateUser(new UserCommandUseCase.UpdateCommand(
                1L, "Marie", "Martin", "RESPONSABLE_PROJET", null
        ));

        assertThat(result.getFirstName()).isEqualTo("Marie");
        assertThat(result.getLastName()).isEqualTo("Martin");
        assertThat(result.getRole().getName()).isEqualTo("RESPONSABLE_PROJET");
    }

    // ===== Helper =====

    private User buildUser(Long id, boolean active, int failedCount) {
        return User.builder()
                .id(id)
                .email(new Email("user" + id + "@menko.com"))
                .passwordHash("$hashed")
                .firstName("User").lastName("Test")
                .role(chefRole)
                .active(active)
                .failedLoginCount(failedCount)
                .createdAt(Instant.now())
                .build();
    }
}
