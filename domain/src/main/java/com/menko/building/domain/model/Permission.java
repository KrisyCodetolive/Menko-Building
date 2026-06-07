package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class Permission {
    private final Long   id;
    private final String name;
    private final String description;
}
