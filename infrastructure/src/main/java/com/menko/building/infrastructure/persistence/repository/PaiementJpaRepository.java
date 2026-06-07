package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.PaiementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaiementJpaRepository extends JpaRepository<PaiementEntity, Long> {

    List<PaiementEntity> findByFactureIdOrderByDatePaiementDesc(Long factureId);

    @Query("SELECT COALESCE(SUM(p.montant), 0) FROM PaiementEntity p WHERE p.factureId = :factureId")
    BigDecimal sumMontantByFactureId(@Param("factureId") Long factureId);
}
