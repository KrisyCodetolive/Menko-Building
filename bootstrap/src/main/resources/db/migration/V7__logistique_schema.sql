-- ============================================================
-- V7 — Phase 6 : Logistique & Livraisons
-- ============================================================

-- ===== FOURNISSEURS =====
CREATE TABLE fournisseurs (
    id              BIGSERIAL       PRIMARY KEY,
    nom             VARCHAR(200)    NOT NULL,
    siret           VARCHAR(14),
    email           VARCHAR(255),
    telephone       VARCHAR(30),
    adresse         TEXT,
    notes           TEXT,
    active          BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_fournisseur_siret UNIQUE (siret)
);

-- ===== NUMÉROTATION AUTOMATIQUE BONS DE LIVRAISON =====
-- Séquence globale pour numéros BL-AAAA-NNNN
CREATE SEQUENCE bl_number_seq START 1 INCREMENT 1;

-- ===== BONS DE LIVRAISON =====
CREATE TABLE bons_livraison (
    id                      BIGSERIAL       PRIMARY KEY,
    project_id              BIGINT          NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
    fournisseur_id          BIGINT          NOT NULL REFERENCES fournisseurs(id) ON DELETE RESTRICT,
    numero                  VARCHAR(20)     NOT NULL UNIQUE,    -- BL-AAAA-NNNN
    date_livraison_prevue   DATE            NOT NULL,
    date_livraison_reelle   DATE,
    statut                  VARCHAR(20)     NOT NULL DEFAULT 'PLANIFIEE',  -- PLANIFIEE, LIVREE, PARTIELLE, ANNULEE
    notes                   TEXT,
    created_by              BIGINT          NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- ===== LIGNES BONS DE LIVRAISON =====
CREATE TABLE lignes_bon_livraison (
    id                  BIGSERIAL       PRIMARY KEY,
    bon_livraison_id    BIGINT          NOT NULL REFERENCES bons_livraison(id) ON DELETE CASCADE,
    materiau_id         BIGINT          REFERENCES materiaux(id) ON DELETE SET NULL,
    reference_materiau  VARCHAR(100)    NOT NULL,
    description         VARCHAR(500)    NOT NULL,
    quantite            NUMERIC(15,3)   NOT NULL,
    unite               VARCHAR(20)     NOT NULL,
    quantite_recue      NUMERIC(15,3)   NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_ligne_quantite      CHECK (quantite > 0),
    CONSTRAINT chk_ligne_qte_recue     CHECK (quantite_recue >= 0)
);

-- ===== INDEX =====
CREATE INDEX idx_fournisseurs_nom           ON fournisseurs(nom);
CREATE INDEX idx_fournisseurs_active        ON fournisseurs(active);

CREATE INDEX idx_bons_livraison_project     ON bons_livraison(project_id);
CREATE INDEX idx_bons_livraison_fournisseur ON bons_livraison(fournisseur_id);
CREATE INDEX idx_bons_livraison_statut      ON bons_livraison(project_id, statut);
CREATE INDEX idx_bons_livraison_date_prevue ON bons_livraison(project_id, date_livraison_prevue DESC);
CREATE INDEX idx_bons_livraison_numero      ON bons_livraison(numero);

CREATE INDEX idx_lignes_bon_id             ON lignes_bon_livraison(bon_livraison_id);
CREATE INDEX idx_lignes_materiau_id        ON lignes_bon_livraison(materiau_id);
