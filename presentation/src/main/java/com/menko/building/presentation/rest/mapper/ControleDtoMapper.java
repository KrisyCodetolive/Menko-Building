package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.presentation.rest.dto.response.ControleMateriauResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ControleDtoMapper {

    @Mapping(target = "statut",
             expression = "java(controle.getStatut() != null ? controle.getStatut().name() : null)")
    ControleMateriauResponse toResponse(ControleMateriau controle);
}
