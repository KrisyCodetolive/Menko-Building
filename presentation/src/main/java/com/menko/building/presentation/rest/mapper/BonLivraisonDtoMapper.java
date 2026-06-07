package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.presentation.rest.dto.response.BonLivraisonResponse;
import com.menko.building.presentation.rest.dto.response.LigneBonLivraisonResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BonLivraisonDtoMapper {

    @Mapping(target = "statut",
             expression = "java(bon.getStatut() != null ? bon.getStatut().name() : null)")
    BonLivraisonResponse toResponse(BonLivraison bon);

    @Mapping(target = "unite",
             expression = "java(ligne.getUnite() != null ? ligne.getUnite().name() : null)")
    LigneBonLivraisonResponse toResponse(LigneBonLivraison ligne);
}
