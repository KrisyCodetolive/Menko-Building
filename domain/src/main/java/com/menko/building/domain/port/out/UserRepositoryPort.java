package com.menko.building.domain.port.out;

import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserQueryUseCase;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.Optional;

public interface UserRepositoryPort {

    Optional<User> findByEmail(Email email);

    Optional<User> findById(Long id);

    Optional<User> findByPasswordResetToken(String token);

    User save(User user);

    boolean existsByEmail(Email email);

    PageResult<User> findAll(UserQueryUseCase.UserFilter filter, PageRequest pageRequest);
}
