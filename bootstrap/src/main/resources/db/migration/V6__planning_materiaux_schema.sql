-- ============================================================
-- V6 — Phase 5 : Planning d'exécution & Matériaux
-- ============================================================

-- ===== PLANNING PHASES =====
CREATE TABLE planning_phases (
    id                  BIGSERIAL      PRIMARY KEY,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    nom                 VARCHAR(100)   NOT NULL,
    type                VARCHAR(50)    NOT NULL,  -- GROS_OEUVRE, SECOND_OEUVRE, FINITIONS, CUSTOM
    date_debut          DATE           NOT NULL,
    date_fin_prevue     DATE           NOT NULL,
    date_fin_reelle     DATE,
    responsable_id      BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    avancement          INT            NOT NULL DEFAULT 0,  -- 0..100
    description         TEXT,
    ordre               INT            NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_avancement CHECK (avancement >= 0 AND avancement <= 100),
    CONSTRAINT chk_dates_phase CHECK (date_fin_prevue >= date_debut)
);

-- ===== MATÉRIAUX =====
CREATE TABLE materiaux (
    id                  BIGSERIAL      PRIMARY KEY,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    reference           VARCHAR(100)   NOT NULL,
    description         VARCHAR(500)   NOT NULL,
    quantite_declaree   NUMERIC(15,3)  NOT NULL,
    quantite_restante   NUMERIC(15,3)  NOT NULL DEFAULT 0,  -- maintenu par le domaine
    unite               VARCHAR(20)    NOT NULL,  -- M2, M3, ML, U, KG, T, L, H, J, FORFAIT
    seuil_alerte        NUMERIC(15,3),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_quantite_declaree CHECK (quantite_declaree >= 0),
    CONSTRAINT chk_seuil_alerte      CHECK (seuil_alerte IS NULL OR seuil_alerte >= 0)
);

-- ===== UTILISATIONS MATÉRIAUX =====
CREATE TABLE materiaux_utilisations (
    id                  BIGSERIAL      PRIMARY KEY,
    materiau_id         BIGINT         NOT NULL REFERENCES materiaux(id) ON DELETE CASCADE,
    quantite            NUMERIC(15,3)  NOT NULL,
    date_utilisation    DATE           NOT NULL,
    notes               TEXT,
    enregistre_par      BIGINT         NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_quantite_utilisation CHECK (quantite > 0)
);

-- ===== CONTRÔLES MATÉRIAUX =====
CREATE TABLE controles_materiaux (
    id                  BIGSERIAL      PRIMARY KEY,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    materiau_id         BIGINT         REFERENCES materiaux(id) ON DELETE SET NULL,
    controleur_id       BIGINT         NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    type_materiau       VARCHAR(200)   NOT NULL,
    date_controle       DATE           NOT NULL,
    observations        TEXT,
    statut              VARCHAR(30)    NOT NULL DEFAULT 'EN_ATTENTE',  -- CONFORME, NON_CONFORME, EN_ATTENTE
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ===== INDEX =====
CREATE INDEX idx_planning_phases_project_id  ON planning_phases(project_id);
CREATE INDEX idx_planning_phases_type        ON planning_phases(type);
CREATE INDEX idx_planning_phases_ordre       ON planning_phases(project_id, ordre);
CREATE INDEX idx_planning_phases_dates       ON planning_phases(project_id, date_debut, date_fin_prevue);

CREATE INDEX idx_materiaux_project_id        ON materiaux(project_id);
CREATE INDEX idx_materiaux_reference         ON materiaux(project_id, reference);

CREATE INDEX idx_mat_util_materiau_id        ON materiaux_utilisations(materiau_id);
CREATE INDEX idx_mat_util_date               ON materiaux_utilisations(materiau_id, date_utilisation DESC);

CREATE INDEX idx_controles_project_id        ON controles_materiaux(project_id);
CREATE INDEX idx_controles_materiau_id       ON controles_materiaux(materiau_id);
CREATE INDEX idx_controles_statut            ON controles_materiaux(project_id, statut);
CREATE INDEX idx_controles_date              ON controles_materiaux(project_id, date_controle DESC);
