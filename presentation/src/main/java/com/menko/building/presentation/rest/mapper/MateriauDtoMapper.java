package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.model.MateriauUtilisation;
import com.menko.building.presentation.rest.dto.response.MateriauResponse;
import com.menko.building.presentation.rest.dto.response.MateriauUtilisationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MateriauDtoMapper {

    @Mapping(target = "unite",
             expression = "java(materiau.getUnite() != null ? materiau.getUnite().name() : null)")
    @Mapping(target = "alerteSeuilBas",
             expression = "java(materiau.isAlertSeuilBas())")
    MateriauResponse toResponse(Materiau materiau);

    MateriauUtilisationResponse toResponse(MateriauUtilisation utilisation);
}
