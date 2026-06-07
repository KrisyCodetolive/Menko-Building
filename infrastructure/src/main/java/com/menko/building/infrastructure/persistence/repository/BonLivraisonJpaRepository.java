package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.BonLivraisonEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BonLivraisonJpaRepository extends JpaRepository<BonLivraisonEntity, Long> {

    @Query("""
            SELECT b FROM BonLivraisonEntity b
            WHERE b.projectId = :projectId
            AND (:statut IS NULL OR b.statut = :statut)
            ORDER BY b.dateLivraisonPrevue DESC
            """)
    Page<BonLivraisonEntity> findByProject(
            @Param("projectId") Long projectId,
            @Param("statut") String statut,
            Pageable pageable
    );

    long countByStatut(String statut);

    java.util.List<BonLivraisonEntity> findByStatutOrderByDateLivraisonPrevueAsc(String statut);

    java.util.List<BonLivraisonEntity> findByProjectIdOrderByDateLivraisonPrevueDesc(Long projectId);
}
