package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Fournisseur;
import com.menko.building.presentation.rest.dto.response.FournisseurResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FournisseurDtoMapper {

    FournisseurResponse toResponse(Fournisseur fournisseur);
}
