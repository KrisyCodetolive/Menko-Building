package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.User;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.infrastructure.persistence.entity.PermissionEntity;
import com.menko.building.infrastructure.persistence.entity.RoleEntity;
import com.menko.building.infrastructure.persistence.entity.UserEntity;
import com.menko.building.infrastructure.persistence.repository.UserJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRepositoryAdapterTest {

    @Mock UserJpaRepository userJpaRepository;
    @Mock EntityManager     entityManager;

    @InjectMocks UserRepositoryAdapter sut;

    // ===== findByEmail =====

    @Test
    void findByEmail_existing_mapsEmailToDomain() {
        when(userJpaRepository.findByEmail("chef@menko.fr"))
                .thenReturn(Optional.of(buildUserEntity("chef@menko.fr", "CHEF_CHANTIER")));

        Optional<User> result = sut.findByEmail(new Email("chef@menko.fr"));

        assertThat(result).isPresent();
        assertThat(result.get().getEmail().value()).isEqualTo("chef@menko.fr");
    }

    @Test
    void findByEmail_existing_mapsRoleAndPermissions() {
        when(userJpaRepository.findByEmail("admin@menko.fr"))
                .thenReturn(Optional.of(buildUserEntity("admin@menko.fr", "ADMIN")));

        User user = sut.findByEmail(new Email("admin@menko.fr")).orElseThrow();

        assertThat(user.getRole()).isNotNull();
        assertThat(user.getRole().getName()).isEqualTo("ADMIN");
        assertThat(user.getRole().getPermissions()).hasSize(1);
        assertThat(user.getRole().getPermissions().iterator().next().getName())
                .isEqualTo("PROJECT_READ");
    }

    @Test
    void findByEmail_notExisting_returnsEmpty() {
        when(userJpaRepository.findByEmail("ghost@menko.fr")).thenReturn(Optional.empty());

        assertThat(sut.findByEmail(new Email("ghost@menko.fr"))).isEmpty();
    }

    // ===== findById =====

    @Test
    void findById_existing_mapsToDomain() {
        when(userJpaRepository.findById(1L))
                .thenReturn(Optional.of(buildUserEntity("user@menko.fr", "DIRECTION")));

        Optional<User> result = sut.findById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(1L);
        assertThat(result.get().getFirstName()).isEqualTo("Jean");
    }

    // ===== existsByEmail =====

    @Test
    void existsByEmail_delegatesToJpa() {
        when(userJpaRepository.existsByEmail("test@menko.fr")).thenReturn(true);

        assertThat(sut.existsByEmail(new Email("test@menko.fr"))).isTrue();
    }

    // ===== helper =====

    private UserEntity buildUserEntity(String email, String roleName) {
        PermissionEntity perm = PermissionEntity.builder()
                .id(1L).name("PROJECT_READ").description("Lire projets")
                .build();
        RoleEntity role = RoleEntity.builder()
                .id(1L).name(roleName).description("Rôle " + roleName)
                .permissions(Set.of(perm))
                .build();
        return UserEntity.builder()
                .id(1L).email(email).passwordHash("$2a$bcrypt")
                .firstName("Jean").lastName("Dupont")
                .role(role).active(true).failedLoginCount(0)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
