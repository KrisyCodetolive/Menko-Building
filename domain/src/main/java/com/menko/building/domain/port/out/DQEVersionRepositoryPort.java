package com.menko.building.domain.port.out;

import com.menko.building.domain.model.DQEVersion;

import java.util.List;
import java.util.Optional;

public interface DQEVersionRepositoryPort {

    Optional<DQEVersion> findById(Long id);

    Optional<DQEVersion> findCurrentByProjectId(Long projectId);

    List<DQEVersion> findAllByProjectId(Long projectId);

    DQEVersion save(DQEVersion version);

    void deactivatePreviousVersions(Long projectId);

    int getNextVersionNumber(Long projectId);
}
