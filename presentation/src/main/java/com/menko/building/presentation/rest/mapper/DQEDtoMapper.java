package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;
import com.menko.building.presentation.rest.dto.response.DQEVersionResponse;
import com.menko.building.presentation.rest.dto.response.LigneDQEResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DQEDtoMapper {

    @Mapping(target = "isCurrent", source = "current")
    DQEVersionResponse toResponse(DQEVersion version);

    @Mapping(target = "unite",
             expression = "java(ligne.getUnite() != null ? ligne.getUnite().name() : null)")
    LigneDQEResponse toResponse(LigneDQE ligne);
}
