package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.IntervenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IntervenantJpaRepository extends JpaRepository<IntervenantEntity, Long> {

    List<IntervenantEntity> findByProjectId(Long projectId);
}
