package com.menko.building.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "dqe_lignes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LigneDQEEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dqe_version_id", nullable = false)
    private Long dqeVersionId;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(length = 100)
    private String reference;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "quantite_estimee", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantiteEstimee;

    @Column(nullable = false, length = 50)
    private String unite;

    @Column(name = "prix_unitaire", nullable = false, precision = 15, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(name = "cout_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal coutTotal;

    @Column(nullable = false)
    private int ordre;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
