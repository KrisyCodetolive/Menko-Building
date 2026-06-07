package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.User;
import com.menko.building.presentation.rest.dto.response.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserDtoMapper {

    @Mapping(target = "email",    source = "email.value")
    @Mapping(target = "role",     source = "role.name")
    @Mapping(target = "locked",   expression = "java(user.isLocked())")
    @Mapping(target = "fullName", expression = "java(user.getFullName())")
    UserResponse toResponse(User user);
}
