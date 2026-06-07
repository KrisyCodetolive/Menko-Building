package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Intervenant;
import com.menko.building.presentation.rest.dto.response.IntervenantResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface IntervenantDtoMapper {

    @Mapping(target = "role",     expression = "java(intervenant.getRole() != null ? intervenant.getRole().name() : null)")
    @Mapping(target = "fullName", expression = "java(intervenant.getFullName())")
    IntervenantResponse toResponse(Intervenant intervenant);
}
