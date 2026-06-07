package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Intervenant;

public interface IntervenantCommandUseCase {

    record CreateCommand(
            Long   projectId,
            String firstName,
            String lastName,
            String role,
            String company,
            String email,
            String phone
    ) {}

    Intervenant createIntervenant(CreateCommand command);

    void deleteIntervenant(Long id);
}
