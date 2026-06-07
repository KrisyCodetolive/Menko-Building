package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Document;

import java.util.List;

public interface DocumentQueryUseCase {

    List<Document> listByProject(Long projectId);

    Document getById(Long id);
}
