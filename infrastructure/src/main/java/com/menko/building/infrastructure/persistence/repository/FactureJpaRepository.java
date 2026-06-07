package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.FactureEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FactureJpaRepository extends JpaRepository<FactureEntity, Long> {

    boolean existsByDevisId(Long devisId);

    @Query("""
            SELECT f FROM FactureEntity f
            WHERE (:projectId IS NULL OR f.projectId = :projectId)
            AND (:devisId IS NULL OR f.devisId = :devisId)
            AND (:statutPaiement IS NULL OR f.statutPaiement = :statutPaiement)
            ORDER BY f.createdAt DESC
            """)
    Page<FactureEntity> findAllWithFilters(
            @Param("projectId") Long projectId,
            @Param("devisId") Long devisId,
            @Param("statutPaiement") String statutPaiement,
            Pageable pageable);

    @Query("SELECT COUNT(f) FROM FactureEntity f WHERE f.statutPaiement IN :statuts")
    long countByStatutPaiementIn(@Param("statuts") java.util.List<String> statuts);
}
