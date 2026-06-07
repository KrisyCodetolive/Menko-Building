package com.menko.building.application.usecase;

import com.menko.building.domain.exception.PlanningPhaseNotFoundException;
import com.menko.building.domain.model.PlanningPhase;
import com.menko.building.domain.port.in.PlanningCommandUseCase;
import com.menko.building.domain.port.in.PlanningQueryUseCase;
import com.menko.building.domain.port.out.PlanningPhaseRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PlanningUseCaseImpl implements PlanningCommandUseCase, PlanningQueryUseCase {

    private final PlanningPhaseRepositoryPort phaseRepository;

    // ===== COMMAND =====

    @Override
    public PlanningPhase createPhase(CreatePhaseCommand command) {
        PlanningPhase phase = PlanningPhase.builder()
                .projectId(command.projectId())
                .nom(command.nom())
                .type(command.type())
                .dateDebut(command.dateDebut())
                .dateFinPrevue(command.dateFinPrevue())
                .responsableId(command.responsableId())
                .avancement(0)
                .description(command.description())
                .ordre(command.ordre())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return phaseRepository.save(phase);
    }

    @Override
    public PlanningPhase updatePhase(UpdatePhaseCommand command) {
        PlanningPhase existing = phaseRepository.findById(command.phaseId())
                .orElseThrow(() -> new PlanningPhaseNotFoundException(command.phaseId()));

        PlanningPhase updated = existing.toBuilder()
                .nom(command.nom() != null ? command.nom() : existing.getNom())
                .type(command.type() != null ? command.type() : existing.getType())
                .dateDebut(command.dateDebut() != null ? command.dateDebut() : existing.getDateDebut())
                .dateFinPrevue(command.dateFinPrevue() != null ? command.dateFinPrevue() : existing.getDateFinPrevue())
                .dateFinReelle(command.dateFinReelle())
                .responsableId(command.responsableId())
                .description(command.description())
                .ordre(command.ordre() > 0 ? command.ordre() : existing.getOrdre())
                .updatedAt(Instant.now())
                .build();

        return phaseRepository.save(updated);
    }

    @Override
    public PlanningPhase updateAvancement(UpdateAvancementCommand command) {
        PlanningPhase existing = phaseRepository.findById(command.phaseId())
                .orElseThrow(() -> new PlanningPhaseNotFoundException(command.phaseId()));

        int avancement = Math.max(0, Math.min(100, command.avancement()));
        PlanningPhase updated = existing.toBuilder()
                .avancement(avancement)
                .updatedAt(Instant.now())
                .build();

        return phaseRepository.save(updated);
    }

    @Override
    public void deletePhase(Long phaseId) {
        if (!phaseRepository.findById(phaseId).isPresent()) {
            throw new PlanningPhaseNotFoundException(phaseId);
        }
        phaseRepository.deleteById(phaseId);
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public List<PlanningPhase> getProjectPlanning(Long projectId) {
        return phaseRepository.findByProjectId(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public PlanningPhase getPhaseById(Long phaseId) {
        return phaseRepository.findById(phaseId)
                .orElseThrow(() -> new PlanningPhaseNotFoundException(phaseId));
    }
}
