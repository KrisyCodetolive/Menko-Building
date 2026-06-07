package com.menko.building.presentation.rest.mapper;

import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.presentation.rest.dto.response.WebhookDeliveryResponse;
import com.menko.building.presentation.rest.dto.response.WebhookResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WebhookMapper {

    WebhookResponse         toResponse(Webhook webhook);
    WebhookDeliveryResponse toDeliveryResponse(WebhookDelivery delivery);
}
