package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.MateriauEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MateriauJpaRepository extends JpaRepository<MateriauEntity, Long> {

    List<MateriauEntity> findByProjectIdOrderByReferenceAsc(Long projectId);

    @Query("SELECT m FROM MateriauEntity m WHERE m.seuilAlerte IS NOT NULL AND m.quantiteRestante <= m.seuilAlerte ORDER BY m.quantiteRestante ASC")
    List<MateriauEntity> findMateriauEnAlerte();
}
