package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentJpaRepository extends JpaRepository<DocumentEntity, Long> {

    List<DocumentEntity> findByProjectIdOrderByCreatedAtDesc(Long projectId);
}
