-- ============================================================
-- V4 — Phase 3 : Documents techniques
-- ============================================================

-- ===== DOCUMENTS =====
CREATE TABLE documents (
    id                  BIGSERIAL      PRIMARY KEY,
    project_id          BIGINT         NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    original_name       VARCHAR(500)   NOT NULL,
    stored_name         VARCHAR(500)   NOT NULL UNIQUE,
    document_type       VARCHAR(100)   NOT NULL,
    mime_type           VARCHAR(255),
    file_size           BIGINT,
    version             INT            NOT NULL DEFAULT 1,
    parent_document_id  BIGINT         REFERENCES documents(id) ON DELETE SET NULL,
    status              VARCHAR(50)    NOT NULL DEFAULT 'ACTIF',
    uploaded_by_user_id BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    storage_path        VARCHAR(1000)  NOT NULL,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ===== TOKENS D'ACCÈS TEMPORAIRES (téléchargement sécurisé) =====
CREATE TABLE document_access_tokens (
    id          BIGSERIAL   PRIMARY KEY,
    document_id BIGINT      NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    used        BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ===== INDEX =====
CREATE INDEX idx_documents_project_id    ON documents(project_id);
CREATE INDEX idx_documents_status        ON documents(status);
CREATE INDEX idx_documents_document_type ON documents(document_type);
CREATE INDEX idx_documents_parent_id     ON documents(parent_document_id);
CREATE INDEX idx_documents_created_at    ON documents(created_at DESC);

CREATE INDEX idx_doc_tokens_token_hash   ON document_access_tokens(token_hash);
CREATE INDEX idx_doc_tokens_document_id  ON document_access_tokens(document_id);
CREATE INDEX idx_doc_tokens_expires_at   ON document_access_tokens(expires_at);
