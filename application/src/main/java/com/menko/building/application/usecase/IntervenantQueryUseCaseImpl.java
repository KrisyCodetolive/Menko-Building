package com.menko.building.application.usecase;

import com.menko.building.domain.exception.IntervenantNotFoundException;
import com.menko.building.domain.model.Intervenant;
import com.menko.building.domain.port.in.IntervenantQueryUseCase;
import com.menko.building.domain.port.out.IntervenantRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IntervenantQueryUseCaseImpl implements IntervenantQueryUseCase {

    private final IntervenantRepositoryPort intervenantRepository;

    @Override
    public List<Intervenant> listByProject(Long projectId) {
        return intervenantRepository.findByProjectId(projectId);
    }

    @Override
    public Intervenant getById(Long id) {
        return intervenantRepository.findById(id)
                .orElseThrow(() -> new IntervenantNotFoundException(id));
    }
}
