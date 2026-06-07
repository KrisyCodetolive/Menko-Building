package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.LigneBonLivraisonEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LigneBonLivraisonJpaRepository extends JpaRepository<LigneBonLivraisonEntity, Long> {

    List<LigneBonLivraisonEntity> findByBonLivraisonIdOrderByIdAsc(Long bonLivraisonId);

    void deleteByBonLivraisonId(Long bonLivraisonId);
}
