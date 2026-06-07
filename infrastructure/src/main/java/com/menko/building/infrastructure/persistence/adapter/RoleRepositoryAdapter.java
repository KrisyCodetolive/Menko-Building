package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Permission;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.port.out.RoleRepositoryPort;
import com.menko.building.domain.valueobject.RoleName;
import com.menko.building.infrastructure.persistence.entity.RoleEntity;
import com.menko.building.infrastructure.persistence.repository.RoleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class RoleRepositoryAdapter implements RoleRepositoryPort {

    private final RoleJpaRepository roleJpaRepository;

    @Override
    public Optional<Role> findByName(RoleName name) {
        return roleJpaRepository.findByName(name.name()).map(this::toDomain);
    }

    @Override
    public List<Role> findAll() {
        return roleJpaRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private Role toDomain(RoleEntity e) {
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
}
