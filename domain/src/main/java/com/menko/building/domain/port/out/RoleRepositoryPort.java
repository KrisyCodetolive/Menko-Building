package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Role;
import com.menko.building.domain.valueobject.RoleName;

import java.util.List;
import java.util.Optional;

public interface RoleRepositoryPort {

    Optional<Role> findByName(RoleName name);

    List<Role> findAll();
}
