package com.menko.building.application.usecase;

import com.menko.building.domain.exception.ControleNotFoundException;
import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.port.in.ControleCommandUseCase;
import com.menko.building.domain.port.in.ControleQueryUseCase;
import com.menko.building.domain.port.out.ControleMateriauRepositoryPort;
import com.menko.building.domain.port.out.PdfExportPort;
import com.menko.building.domain.valueobject.ControleStatut;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ControleUseCaseImpl implements ControleCommandUseCase, ControleQueryUseCase {

    private final ControleMateriauRepositoryPort controleRepository;
    private final PdfExportPort                  pdfExportPort;

    // ===== COMMAND =====

    @Override
    public ControleMateriau createControle(CreateControleCommand command) {
        ControleMateriau controle = ControleMateriau.builder()
                .projectId(command.projectId())
                .materiauId(command.materiauId())
                .controleurId(command.controleurId())
                .typeMateriau(command.typeMateriau())
                .dateControle(command.dateControle())
                .observations(command.observations())
                .statut(command.statut() != null ? command.statut() : ControleStatut.EN_ATTENTE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return controleRepository.save(controle);
    }

    @Override
    public ControleMateriau updateControle(UpdateControleCommand command) {
        ControleMateriau existing = controleRepository.findById(command.controleId())
                .orElseThrow(() -> new ControleNotFoundException(command.controleId()));

        ControleMateriau updated = existing.toBuilder()
                .typeMateriau(command.typeMateriau() != null ? command.typeMateriau() : existing.getTypeMateriau())
                .dateControle(command.dateControle() != null ? command.dateControle() : existing.getDateControle())
                .observations(command.observations())
                .statut(command.statut() != null ? command.statut() : existing.getStatut())
                .updatedAt(Instant.now())
                .build();

        return controleRepository.save(updated);
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public List<ControleMateriau> getProjectControles(Long projectId) {
        return controleRepository.findByProjectId(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public ControleMateriau getControleById(Long controleId) {
        return controleRepository.findById(controleId)
                .orElseThrow(() -> new ControleNotFoundException(controleId));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportControlePdf(Long controleId) {
        ControleMateriau controle = controleRepository.findById(controleId)
                .orElseThrow(() -> new ControleNotFoundException(controleId));
        return pdfExportPort.generateControlePdf(
                new PdfExportPort.ControlePdfData(controle, null, null)
        );
    }
}
