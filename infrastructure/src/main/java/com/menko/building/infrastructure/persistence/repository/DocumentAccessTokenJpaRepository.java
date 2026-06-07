package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.DocumentAccessTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface DocumentAccessTokenJpaRepository extends JpaRepository<DocumentAccessTokenEntity, Long> {

    Optional<DocumentAccessTokenEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE DocumentAccessTokenEntity t SET t.used = true WHERE t.id = :id")
    void markAsUsed(@Param("id") Long id);

    @Modifying
    @Query("DELETE FROM DocumentAccessTokenEntity t WHERE t.expiresAt < :now")
    void deleteExpiredTokens(@Param("now") Instant now);
}
