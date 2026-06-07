package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.DQEVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DQEVersionJpaRepository extends JpaRepository<DQEVersionEntity, Long> {

    @Query("SELECT v FROM DQEVersionEntity v WHERE v.projectId = :projectId AND v.isCurrent = true")
    Optional<DQEVersionEntity> findCurrentByProjectId(@Param("projectId") Long projectId);

    List<DQEVersionEntity> findAllByProjectIdOrderByVersionNumberDesc(Long projectId);

    @Query("SELECT COALESCE(MAX(v.versionNumber), 0) FROM DQEVersionEntity v WHERE v.projectId = :projectId")
    int findMaxVersionNumber(@Param("projectId") Long projectId);

    @Modifying
    @Query("UPDATE DQEVersionEntity v SET v.isCurrent = false WHERE v.projectId = :projectId")
    void deactivateAllByProjectId(@Param("projectId") Long projectId);
}
