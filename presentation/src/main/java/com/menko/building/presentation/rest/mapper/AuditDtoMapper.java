package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.valueobject.UserId;
import com.menko.building.presentation.rest.dto.response.AuditLogResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AuditDtoMapper {

    @Mapping(target = "userId", expression = "java(mapUserId(entry.getUserId()))")
    AuditLogResponse toResponse(AuditEntry entry);

    default Long mapUserId(UserId userId) {
        return userId != null ? userId.value() : null;
    }
}
