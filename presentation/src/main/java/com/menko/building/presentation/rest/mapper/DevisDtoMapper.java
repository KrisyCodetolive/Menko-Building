package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Devis;
import com.menko.building.presentation.rest.dto.response.DevisResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DevisDtoMapper {

    @Mapping(target = "statut",
             expression = "java(devis.getStatut() != null ? devis.getStatut().name() : null)")
    DevisResponse toResponse(Devis devis);
}
