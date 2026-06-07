package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.TypeNotification;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Notification {

    private Long             id;
    private Long             userId;
    private TypeNotification type;
    private String           titre;
    private String           message;
    private Long             projectId;
    private boolean          lue;
    private Instant          createdAt;
}
