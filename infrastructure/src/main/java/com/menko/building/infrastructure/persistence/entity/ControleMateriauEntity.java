package com.menko.building.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "controles_materiaux")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ControleMateriauEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "materiau_id")
    private Long materiauId;

    @Column(name = "controleur_id", nullable = false)
    private Long controleurId;

    @Column(name = "type_materiau", nullable = false, length = 200)
    private String typeMateriau;

    @Column(name = "date_controle", nullable = false)
    private LocalDate dateControle;

    @Column(columnDefinition = "TEXT")
    private String observations;

    @Column(nullable = false, length = 30)
    private String statut;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
