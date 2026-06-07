package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.util.Collections;
import java.util.Set;

@Getter
@Builder
public class Role {

    private final Long   id;
    private final String name;
    private final String description;

    @Builder.Default
    private final Set<Permission> permissions = Collections.emptySet();

    public boolean hasPermission(String permissionName) {
        return permissions.stream().anyMatch(p -> p.getName().equals(permissionName));
    }
}
