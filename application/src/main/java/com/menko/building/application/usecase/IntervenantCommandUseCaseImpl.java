package com.menko.building.application.usecase;

import com.menko.building.domain.exception.IntervenantNotFoundException;
import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.model.Intervenant;
import com.menko.building.domain.port.in.IntervenantCommandUseCase;
import com.menko.building.domain.port.out.IntervenantRepositoryPort;
import com.menko.building.domain.port.out.ProjectRepositoryPort;
import com.menko.building.domain.valueobject.IntervenantRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class IntervenantCommandUseCaseImpl implements IntervenantCommandUseCase {

    private final IntervenantRepositoryPort intervenantRepository;
    private final ProjectRepositoryPort     projectRepository;

    @Override
    public Intervenant createIntervenant(CreateCommand command) {
        projectRepository.findById(command.projectId())
                .orElseThrow(() -> new ProjectNotFoundException(command.projectId()));

        IntervenantRole role = IntervenantRole.fromString(command.role());

        Intervenant intervenant = Intervenant.builder()
                .projectId(command.projectId())
                .firstName(command.firstName())
                .lastName(command.lastName())
                .role(role)
                .company(command.company())
                .email(command.email())
                .phone(command.phone())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        return intervenantRepository.save(intervenant);
    }

    @Override
    public void deleteIntervenant(Long id) {
        intervenantRepository.findById(id)
                .orElseThrow(() -> new IntervenantNotFoundException(id));
        intervenantRepository.deleteById(id);
    }
}
