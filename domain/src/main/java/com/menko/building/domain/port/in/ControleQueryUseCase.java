package com.menko.building.domain.port.in;

import com.menko.building.domain.model.ControleMateriau;

import java.util.List;

public interface ControleQueryUseCase {

    List<ControleMateriau> getProjectControles(Long projectId);

    ControleMateriau getControleById(Long controleId);

    byte[] exportControlePdf(Long controleId);
}
