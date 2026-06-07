package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DocumentNotFoundException;
import com.menko.building.domain.model.Document;
import com.menko.building.domain.port.in.DocumentQueryUseCase;
import com.menko.building.domain.port.out.DocumentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentQueryUseCaseImpl implements DocumentQueryUseCase {

    private final DocumentRepositoryPort documentRepository;

    @Override
    public List<Document> listByProject(Long projectId) {
        return documentRepository.findByProjectId(projectId);
    }

    @Override
    public Document getById(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException(id));
    }
}
