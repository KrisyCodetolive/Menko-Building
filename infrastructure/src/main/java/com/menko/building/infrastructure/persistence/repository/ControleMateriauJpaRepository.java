package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.ControleMateriauEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ControleMateriauJpaRepository extends JpaRepository<ControleMateriauEntity, Long> {

    List<ControleMateriauEntity> findByProjectIdOrderByDateControleDesc(Long projectId);
}
