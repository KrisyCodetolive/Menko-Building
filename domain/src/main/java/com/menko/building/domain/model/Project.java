package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.ProjectStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

@Getter
@Builder(toBuilder = true)
public class Project {

    private Long          id;
    private String        projectNumber;
    private String        name;
    private String        clientName;
    private String        location;
    private String        description;
    private ProjectStatus status;
    private LocalDate     startDate;
    private LocalDate     plannedEndDate;
    private LocalDate     actualEndDate;
    private Long          createdByUserId;
    private Set<Long>     assignedUserIds;
    private Instant       createdAt;
    private Instant       updatedAt;
}
