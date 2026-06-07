-- ============================================================
-- V9 — Audit complet + Webhooks (Phase 8)
-- ============================================================

-- ===== INDEX manquants sur audit_logs =====
-- Recherche fréquente par entité + date (ex : historique d'un projet)
CREATE INDEX idx_audit_entity    ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_user      ON audit_logs(user_id);
CREATE INDEX idx_audit_action    ON audit_logs(action);
CREATE INDEX idx_audit_created   ON audit_logs(created_at DESC);

-- ===== WEBHOOKS =====
-- Abonnements sortants : Menko Building notifie des systèmes externes
-- via HTTP POST signé HMAC-SHA256
CREATE TABLE webhooks (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    url         VARCHAR(1000) NOT NULL,
    -- Événements souscrits, séparés par virgule
    -- ex: 'DEVIS_VALIDE,LIVRAISON_LIVREE,PHASE_TERMINEE'
    events      TEXT         NOT NULL,
    -- Secret HMAC-SHA256 — stocké hashé, jamais en clair
    secret_hash VARCHAR(255) NOT NULL,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by  BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Historique des envois webhook (pour débogage et rejeu)
CREATE TABLE webhook_deliveries (
    id              BIGSERIAL    PRIMARY KEY,
    webhook_id      BIGINT       NOT NULL REFERENCES webhooks(id) ON DELETE CASCADE,
    event_type      VARCHAR(100) NOT NULL,
    payload         JSONB        NOT NULL,
    response_status INT,
    response_body   TEXT,
    success         BOOLEAN      NOT NULL DEFAULT FALSE,
    attempt_count   INT          NOT NULL DEFAULT 1,
    delivered_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_webhook_deliveries_webhook  ON webhook_deliveries(webhook_id);
CREATE INDEX idx_webhook_deliveries_event    ON webhook_deliveries(event_type);
CREATE INDEX idx_webhook_deliveries_success  ON webhook_deliveries(success);
CREATE INDEX idx_webhook_deliveries_date     ON webhook_deliveries(delivered_at DESC);
