-- ============================================================
-- V1 — Schéma initial Phase 1
-- Tables : roles, permissions, role_permissions, users,
--          refresh_tokens, audit_logs
-- ============================================================

-- ===== RÔLES =====
CREATE TABLE roles (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ===== PERMISSIONS granulaires =====
CREATE TABLE permissions (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

-- ===== PIVOT rôles <-> permissions (many-to-many) =====
CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL REFERENCES roles(id)       ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- ===== UTILISATEURS =====
CREATE TABLE users (
    id                           BIGSERIAL    PRIMARY KEY,
    email                        VARCHAR(255) NOT NULL UNIQUE,
    password_hash                VARCHAR(255) NOT NULL,
    first_name                   VARCHAR(100) NOT NULL,
    last_name                    VARCHAR(100) NOT NULL,
    role_id                      BIGINT       NOT NULL REFERENCES roles(id),
    is_active                    BOOLEAN      NOT NULL DEFAULT TRUE,
    -- Verrouillage : 5 tentatives échouées → locked_until = NOW() + 30min
    failed_login_count           INT          NOT NULL DEFAULT 0,
    locked_until                 TIMESTAMPTZ,
    last_login_at                TIMESTAMPTZ,
    -- Réinitialisation mot de passe (token email, durée 1h)
    password_reset_token         VARCHAR(255),
    password_reset_token_expiry  TIMESTAMPTZ,
    created_at                   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ===== REFRESH TOKENS JWT (rotation à chaque usage) =====
CREATE TABLE refresh_tokens (
    id          BIGSERIAL    PRIMARY KEY,
    -- Stocké hashé SHA-256 — jamais le token brut en base
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    revoked_at  TIMESTAMPTZ,
    ip_address  VARCHAR(45),
    user_agent  VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ===== JOURNAL D'AUDIT =====
-- Log immuable : toutes les actions (CREATE, UPDATE, DELETE, LOGIN, LOGOUT…)
CREATE TABLE audit_logs (
    id            BIGSERIAL    PRIMARY KEY,
    -- user_id peut être NULL si l'utilisateur a été supprimé
    user_id       BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    action        VARCHAR(100) NOT NULL,
    entity_type   VARCHAR(100),
    entity_id     VARCHAR(100),
    old_value     JSONB,
    new_value     JSONB,
    ip_address    VARCHAR(45),
    user_agent    VARCHAR(500),
    success       BOOLEAN      NOT NULL DEFAULT TRUE,
    error_message VARCHAR(500),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ===== INDEX =====

-- users
CREATE INDEX idx_users_email     ON users(email);
CREATE INDEX idx_users_role_id   ON users(role_id);
CREATE INDEX idx_users_is_active ON users(is_active);

-- refresh_tokens
CREATE INDEX idx_refresh_tokens_user_id  ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_hash     ON refresh_tokens(token_hash);
CREATE INDEX idx_refresh_tokens_expires  ON refresh_tokens(expires_at);

-- audit_logs
CREATE INDEX idx_audit_logs_user_id    ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_action     ON audit_logs(action);
CREATE INDEX idx_audit_logs_entity     ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at DESC);
