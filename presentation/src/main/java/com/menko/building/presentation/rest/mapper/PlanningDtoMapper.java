package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.PlanningPhase;
import com.menko.building.presentation.rest.dto.response.PlanningPhaseResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PlanningDtoMapper {

    @Mapping(target = "type",
             expression = "java(phase.getType() != null ? phase.getType().name() : null)")
    @Mapping(target = "enRetard",
             expression = "java(phase.isEnRetard())")
    PlanningPhaseResponse toResponse(PlanningPhase phase);
}
