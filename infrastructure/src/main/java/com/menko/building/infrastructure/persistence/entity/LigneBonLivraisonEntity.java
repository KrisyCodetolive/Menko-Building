package com.menko.building.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "lignes_bon_livraison")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LigneBonLivraisonEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bon_livraison_id", nullable = false)
    private Long bonLivraisonId;

    @Column(name = "materiau_id")
    private Long materiauId;

    @Column(name = "reference_materiau", nullable = false, length = 100)
    private String referenceMateriau;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal quantite;

    @Column(nullable = false, length = 20)
    private String unite;

    @Column(name = "quantite_recue", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantiteRecue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
