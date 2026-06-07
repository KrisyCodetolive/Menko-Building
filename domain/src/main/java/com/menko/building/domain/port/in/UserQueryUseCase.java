package com.menko.building.domain.port.in;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.User;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

public interface UserQueryUseCase {

    record UserFilter(String search, Boolean active) {}

    User getCurrentUser(Long userId);

    User getUserById(Long userId);

    PageResult<User> listUsers(UserFilter filter, PageRequest pageRequest);

    PageResult<AuditEntry> getUserLoginHistory(Long userId, PageRequest pageRequest);
}
