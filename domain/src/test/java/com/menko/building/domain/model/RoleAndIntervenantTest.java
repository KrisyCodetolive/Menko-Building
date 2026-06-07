package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.IntervenantRole;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class RoleAndIntervenantTest {

    @Test
    void hasPermission_existingPermission_returnsTrue() {
        Permission perm = Permission.builder().id(1L).name("PROJECT_READ").build();
        Role role = Role.builder().id(1L).name("ADMIN").permissions(Set.of(perm)).build();
        assertThat(role.hasPermission("PROJECT_READ")).isTrue();
    }

    @Test
    void hasPermission_missingPermission_returnsFalse() {
        Permission perm = Permission.builder().id(1L).name("PROJECT_READ").build();
        Role role = Role.builder().id(1L).name("ADMIN").permissions(Set.of(perm)).build();
        assertThat(role.hasPermission("PROJECT_DELETE")).isFalse();
    }

    @Test
    void hasPermission_emptyPermissions_returnsFalse() {
        Role role = Role.builder().id(1L).name("DIRECTION").permissions(Collections.emptySet()).build();
        assertThat(role.hasPermission("ANY")).isFalse();
    }

    @Test
    void intervenant_getFullName_concatenates() {
        Intervenant intervenant = Intervenant.builder()
                .id(1L).projectId(1L).firstName("Ali").lastName("Koné")
                .role(IntervenantRole.CHEF_CHANTIER).build();
        assertThat(intervenant.getFullName()).isEqualTo("Ali Koné");
    }
}
