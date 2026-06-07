package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Permission;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserQueryUseCase;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.infrastructure.persistence.entity.RoleEntity;
import com.menko.building.infrastructure.persistence.entity.UserEntity;
import com.menko.building.infrastructure.persistence.repository.UserJpaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository userJpaRepository;
    private final EntityManager     entityManager;

    @Override
    public Optional<User> findByEmail(Email email) {
        return userJpaRepository.findByEmail(email.value()).map(this::toDomain);
    }

    @Override
    public Optional<User> findById(Long id) {
        return userJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<User> findByPasswordResetToken(String token) {
        return userJpaRepository.findByPasswordResetToken(token).map(this::toDomain);
    }

    @Override
    public User save(User user) {
        return toDomain(userJpaRepository.save(toEntity(user)));
    }

    @Override
    public boolean existsByEmail(Email email) {
        return userJpaRepository.existsByEmail(email.value());
    }

    @Override
    public PageResult<User> findAll(UserQueryUseCase.UserFilter filter, PageRequest pageRequest) {
        Specification<UserEntity> spec = buildSpec(filter);
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<UserEntity> page = userJpaRepository.findAll(spec, pageable);
        return PageResult.of(
                page.getContent().stream().map(this::toDomain).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    private Specification<UserEntity> buildSpec(UserQueryUseCase.UserFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = "%" + filter.search().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("firstName")), pattern),
                        cb.like(cb.lower(root.get("lastName")), pattern)
                ));
            }
            if (filter.active() != null) {
                predicates.add(cb.equal(root.get("active"), filter.active()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private org.springframework.data.domain.PageRequest toSpringPageable(PageRequest pageRequest) {
        Sort sort = "asc".equalsIgnoreCase(pageRequest.sortDirection())
                ? Sort.by(pageRequest.sortBy()).ascending()
                : Sort.by(pageRequest.sortBy()).descending();
        return org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(), sort);
    }

    private User toDomain(UserEntity e) {
        return User.builder()
                .id(e.getId())
                .email(new Email(e.getEmail()))
                .passwordHash(e.getPasswordHash())
                .firstName(e.getFirstName())
                .lastName(e.getLastName())
                .role(e.getRole() != null ? toDomainRole(e.getRole()) : null)
                .active(e.isActive())
                .failedLoginCount(e.getFailedLoginCount())
                .lockedUntil(e.getLockedUntil())
                .lastLoginAt(e.getLastLoginAt())
                .passwordResetToken(e.getPasswordResetToken())
                .passwordResetTokenExpiry(e.getPasswordResetTokenExpiry())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private Role toDomainRole(RoleEntity e) {
        Set<Permission> permissions = e.getPermissions().stream()
                .map(p -> Permission.builder()
                        .id(p.getId())
                        .name(p.getName())
                        .description(p.getDescription())
                        .build())
                .collect(Collectors.toSet());
        return Role.builder()
                .id(e.getId())
                .name(e.getName())
                .description(e.getDescription())
                .permissions(permissions)
                .build();
    }

    private UserEntity toEntity(User u) {
        UserEntity.UserEntityBuilder builder = UserEntity.builder()
                .id(u.getId())
                .email(u.getEmail().value())
                .passwordHash(u.getPasswordHash())
                .firstName(u.getFirstName())
                .lastName(u.getLastName())
                .active(u.isActive())
                .failedLoginCount(u.getFailedLoginCount())
                .lockedUntil(u.getLockedUntil())
                .lastLoginAt(u.getLastLoginAt())
                .passwordResetToken(u.getPasswordResetToken())
                .passwordResetTokenExpiry(u.getPasswordResetTokenExpiry())
                .createdAt(u.getCreatedAt())
                .updatedAt(u.getUpdatedAt());

        if (u.getRole() != null && u.getRole().getId() != null) {
            // Proxy JPA — évite un SELECT supplémentaire pour juste stocker la FK
            builder.role(entityManager.getReference(RoleEntity.class, u.getRole().getId()));
        }

        return builder.build();
    }
}
