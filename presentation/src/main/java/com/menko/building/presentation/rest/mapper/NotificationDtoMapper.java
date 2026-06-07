package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Notification;
import com.menko.building.presentation.rest.dto.response.NotificationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationDtoMapper {

    @Mapping(target = "type", expression = "java(notification.getType().name())")
    NotificationResponse toResponse(Notification notification);
}
