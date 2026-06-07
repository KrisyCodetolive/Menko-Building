-- ============================================================
-- V5 — Phase 4 : Devis, Facturation & DQE
-- ============================================================

-- ===== SÉQUENCES NUMÉROTATION AUTO =====
CREATE SEQUENCE devis_number_seq   START 1 INCREMENT 1;
CREATE SEQUENCE facture_number_seq START 1 INCREMENT 1;

-- ===== DEVIS =====
CREATE TABLE devis (
    id                  BIGSERIAL      PRIMARY KEY,
    devis_number        VARCHAR(50)    NOT NULL UNIQUE,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
    client_name         VARCHAR(255)   NOT NULL,
    description         TEXT,
    montant_ht          NUMERIC(15,2)  NOT NULL DEFAULT 0,
    taux_tva            NUMERIC(5,2)   NOT NULL DEFAULT 20.00,
    montant_ttc         NUMERIC(15,2)  NOT NULL DEFAULT 0,
    statut              VARCHAR(50)    NOT NULL DEFAULT 'BROUILLON',
    created_by_user_id  BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ===== FACTURES =====
CREATE TABLE factures (
    id                  BIGSERIAL      PRIMARY KEY,
    facture_number      VARCHAR(50)    NOT NULL UNIQUE,
    devis_id            BIGINT         NOT NULL REFERENCES devis(id) ON DELETE RESTRICT,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
    montant_ht          NUMERIC(15,2)  NOT NULL,
    taux_tva            NUMERIC(5,2)   NOT NULL DEFAULT 20.00,
    montant_ttc         NUMERIC(15,2)  NOT NULL,
    statut_paiement     VARCHAR(50)    NOT NULL DEFAULT 'ATTENTE',
    created_by_user_id  BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ===== PAIEMENTS =====
CREATE TABLE paiements (
    id                  BIGSERIAL      PRIMARY KEY,
    facture_id          BIGINT         NOT NULL REFERENCES factures(id) ON DELETE CASCADE,
    montant             NUMERIC(15,2)  NOT NULL,
    date_paiement       DATE           NOT NULL,
    reference           VARCHAR(255),
    created_by_user_id  BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ===== DQE VERSIONS (historique des révisions DQE par projet) =====
CREATE TABLE dqe_versions (
    id                  BIGSERIAL      PRIMARY KEY,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    version_number      INT            NOT NULL DEFAULT 1,
    budget_total        NUMERIC(15,2)  NOT NULL DEFAULT 0,
    notes               TEXT,
    is_current          BOOLEAN        NOT NULL DEFAULT TRUE,
    created_by_user_id  BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    UNIQUE (project_id, version_number)
);

-- ===== DQE LIGNES =====
CREATE TABLE dqe_lignes (
    id                  BIGSERIAL      PRIMARY KEY,
    dqe_version_id      BIGINT         NOT NULL REFERENCES dqe_versions(id) ON DELETE CASCADE,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    reference           VARCHAR(100),
    description         TEXT           NOT NULL,
    quantite_estimee    NUMERIC(15,3)  NOT NULL,
    unite               VARCHAR(50)    NOT NULL,
    prix_unitaire       NUMERIC(15,2)  NOT NULL,
    cout_total          NUMERIC(15,2)  NOT NULL DEFAULT 0,
    ordre               INT            NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ===== INDEX =====
CREATE INDEX idx_devis_project_id         ON devis(project_id);
CREATE INDEX idx_devis_statut             ON devis(statut);
CREATE INDEX idx_devis_created_at         ON devis(created_at DESC);

CREATE INDEX idx_factures_devis_id        ON factures(devis_id);
CREATE INDEX idx_factures_project_id      ON factures(project_id);
CREATE INDEX idx_factures_statut_paiement ON factures(statut_paiement);

CREATE INDEX idx_paiements_facture_id     ON paiements(facture_id);
CREATE INDEX idx_paiements_date           ON paiements(date_paiement DESC);

CREATE INDEX idx_dqe_versions_project_id  ON dqe_versions(project_id);
CREATE INDEX idx_dqe_versions_is_current  ON dqe_versions(project_id, is_current);

CREATE INDEX idx_dqe_lignes_version_id    ON dqe_lignes(dqe_version_id);
CREATE INDEX idx_dqe_lignes_project_id    ON dqe_lignes(project_id);
CREATE INDEX idx_dqe_lignes_ordre         ON dqe_lignes(dqe_version_id, ordre);
