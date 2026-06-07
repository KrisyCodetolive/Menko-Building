package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, Long> {

    @Query("SELECT n FROM NotificationEntity n WHERE n.userId = :userId AND (:lue IS NULL OR n.lue = :lue) ORDER BY n.createdAt DESC")
    Page<NotificationEntity> findByUserAndLue(@Param("userId") Long userId,
                                               @Param("lue") Boolean lue,
                                               Pageable pageable);

    long countByUserIdAndLueFalse(Long userId);

    @Modifying
    @Query("UPDATE NotificationEntity n SET n.lue = true WHERE n.userId = :userId AND n.lue = false")
    void markAllReadForUser(@Param("userId") Long userId);
}
