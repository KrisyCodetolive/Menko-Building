package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Builder(toBuilder = true)
public class DQEVersion {

    private Long          id;
    private Long          projectId;
    private int           versionNumber;
    private BigDecimal    budgetTotal;
    private String        notes;
    private boolean       isCurrent;
    private Long          createdByUserId;
    private Instant       createdAt;
    private List<LigneDQE> lignes;
}
