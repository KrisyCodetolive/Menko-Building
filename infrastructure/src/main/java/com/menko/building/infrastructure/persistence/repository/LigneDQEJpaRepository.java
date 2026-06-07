package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.LigneDQEEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LigneDQEJpaRepository extends JpaRepository<LigneDQEEntity, Long> {

    List<LigneDQEEntity> findByDqeVersionIdOrderByOrdreAsc(Long dqeVersionId);
}
