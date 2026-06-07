package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.ProjectEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProjectJpaRepository extends JpaRepository<ProjectEntity, Long> {

    @Query("""
            SELECT DISTINCT p FROM ProjectEntity p
            WHERE (LOWER(p.name) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%'))
                   OR LOWER(p.clientName) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%')))
            AND (CAST(:status AS string) IS NULL OR p.status = :status)
            """)
    Page<ProjectEntity> findAllWithFilters(
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable);

    @Query("""
            SELECT DISTINCT p FROM ProjectEntity p
            JOIN p.assignments a
            WHERE a.userId = :userId
            AND (LOWER(p.name) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%'))
                 OR LOWER(p.clientName) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%')))
            AND (CAST(:status AS string) IS NULL OR p.status = :status)
            """)
    Page<ProjectEntity> findAllForUser(
            @Param("userId") Long userId,
            @Param("search") String search,
            @Param("status") String status,
            Pageable pageable);

    long countByStatus(String status);

    Optional<ProjectEntity> findByIdAndStatus(Long id, String status);
}
