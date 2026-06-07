package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.DevisEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface DevisJpaRepository extends JpaRepository<DevisEntity, Long> {

    @Query("""
            SELECT d FROM DevisEntity d
            WHERE (:projectId IS NULL OR d.projectId = :projectId)
            AND (:statut IS NULL OR d.statut = :statut)
            ORDER BY d.createdAt DESC
            """)
    Page<DevisEntity> findAllWithFilters(
            @Param("projectId") Long projectId,
            @Param("statut") String statut,
            Pageable pageable);

    long countByStatut(String statut);

    @Query("SELECT COALESCE(SUM(d.montantTtc), 0) FROM DevisEntity d WHERE d.statut = :statut")
    BigDecimal sumMontantTtcByStatut(@Param("statut") String statut);

    @Query("SELECT d FROM DevisEntity d WHERE d.statut = :statut AND d.createdAt < :before ORDER BY d.createdAt ASC")
    List<DevisEntity> findByStatutAndCreatedAtBefore(@Param("statut") String statut, @Param("before") Instant before);
}
