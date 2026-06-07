package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.MateriauUtilisationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface MateriauUtilisationJpaRepository extends JpaRepository<MateriauUtilisationEntity, Long> {

    List<MateriauUtilisationEntity> findByMateriauIdOrderByDateUtilisationDesc(Long materiauId);

    @Query("SELECT COALESCE(SUM(u.quantite), 0) FROM MateriauUtilisationEntity u WHERE u.materiauId = :materiauId")
    BigDecimal sumQuantiteByMateriauId(@Param("materiauId") Long materiauId);
}
