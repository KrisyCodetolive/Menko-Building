package com.menko.building.domain.port.in;

import com.menko.building.domain.model.User;

public interface UserCommandUseCase {

    record CreateCommand(
            String  email,
            String  password,
            String  firstName,
            String  lastName,
            String  roleName
    ) {}

    record UpdateCommand(
            Long    userId,
            String  firstName,
            String  lastName,
            String  roleName,
            Boolean active
    ) {}

    User createUser(CreateCommand command);

    User updateUser(UpdateCommand command);

    void deactivateUser(Long userId);

    void unlockUser(Long userId);
}
