package com.menko.building.domain.port.in;

import com.menko.building.domain.model.DQEVersion;

import java.util.List;

public interface DQEQueryUseCase {

    DQEVersion getCurrentDQE(Long projectId);

    DQEVersion getDQEVersionById(Long versionId);

    List<DQEVersion> getDQEHistory(Long projectId);

    byte[] exportToExcel(Long dqeVersionId, String projectName);
}
