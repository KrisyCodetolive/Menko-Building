package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Document;

import java.util.List;
import java.util.Optional;

public interface DocumentRepositoryPort {

    Optional<Document> findById(Long id);

    List<Document> findByProjectId(Long projectId);

    Document save(Document document);

    void deleteById(Long id);
}
