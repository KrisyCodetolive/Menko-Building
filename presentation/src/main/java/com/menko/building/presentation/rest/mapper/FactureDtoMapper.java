package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Facture;
import com.menko.building.domain.model.Paiement;
import com.menko.building.presentation.rest.dto.response.FactureResponse;
import com.menko.building.presentation.rest.dto.response.PaiementResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FactureDtoMapper {

    @Mapping(target = "statutPaiement",
             expression = "java(facture.getStatutPaiement() != null ? facture.getStatutPaiement().name() : null)")
    FactureResponse toResponse(Facture facture);

    PaiementResponse toResponse(Paiement paiement);
}
