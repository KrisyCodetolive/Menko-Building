package com.menko.building.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "materiaux")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MateriauEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 100)
    private String reference;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "quantite_declaree", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantiteDeclaree;

    @Column(name = "quantite_restante", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantiteRestante;

    @Column(nullable = false, length = 20)
    private String unite;

    @Column(name = "seuil_alerte", precision = 15, scale = 3)
    private BigDecimal seuilAlerte;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
