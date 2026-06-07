package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Document;
import com.menko.building.presentation.rest.dto.response.DocumentResponse;
import com.menko.building.presentation.rest.dto.response.DocumentSummaryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DocumentDtoMapper {

    @Mapping(target = "documentType",
             expression = "java(document.getDocumentType() != null ? document.getDocumentType().name() : null)")
    @Mapping(target = "status",
             expression = "java(document.getStatus() != null ? document.getStatus().name() : null)")
    DocumentResponse toResponse(Document document);

    @Mapping(target = "documentType",
             expression = "java(document.getDocumentType() != null ? document.getDocumentType().name() : null)")
    @Mapping(target = "status",
             expression = "java(document.getStatus() != null ? document.getStatus().name() : null)")
    DocumentSummaryResponse toSummaryResponse(Document document);
}
