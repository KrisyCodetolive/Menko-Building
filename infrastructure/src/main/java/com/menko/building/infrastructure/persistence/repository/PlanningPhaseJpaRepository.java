package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.PlanningPhaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PlanningPhaseJpaRepository extends JpaRepository<PlanningPhaseEntity, Long> {

    List<PlanningPhaseEntity> findByProjectIdOrderByOrdreAsc(Long projectId);

    @Query("SELECT p FROM PlanningPhaseEntity p WHERE p.avancement < 100 AND p.dateFinPrevue < :today ORDER BY p.dateFinPrevue ASC")
    List<PlanningPhaseEntity> findPhasesEnRetard(@Param("today") LocalDate today);
}
