package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.FournisseurEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FournisseurJpaRepository extends JpaRepository<FournisseurEntity, Long> {

    Optional<FournisseurEntity> findBySiret(String siret);

    @Query("""
            SELECT f FROM FournisseurEntity f
            WHERE (LOWER(f.nom) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%'))
                   OR LOWER(COALESCE(f.siret, '')) LIKE LOWER(CONCAT('%', COALESCE(:search, ''), '%')))
            AND (:activeOnly IS NULL OR f.active = :activeOnly)
            ORDER BY f.nom ASC
            """)
    Page<FournisseurEntity> search(
            @Param("search") String search,
            @Param("activeOnly") Boolean activeOnly,
            Pageable pageable
    );
}
