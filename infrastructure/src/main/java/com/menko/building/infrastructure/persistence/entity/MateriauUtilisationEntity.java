package com.menko.building.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "materiaux_utilisations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MateriauUtilisationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "materiau_id", nullable = false)
    private Long materiauId;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal quantite;

    @Column(name = "date_utilisation", nullable = false)
    private LocalDate dateUtilisation;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "enregistre_par", nullable = false)
    private Long enregistrePar;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
