-- ============================================================
-- V3 — Phase 2 : Projets, affectations, intervenants
-- ============================================================

-- ===== SÉQUENCE pour numérotation auto des projets =====
CREATE SEQUENCE project_number_seq START 1;

-- ===== PROJETS =====
CREATE TABLE projects (
    id                BIGSERIAL    PRIMARY KEY,
    project_number    VARCHAR(20)  NOT NULL UNIQUE,
    name              VARCHAR(255) NOT NULL,
    client_name       VARCHAR(255) NOT NULL,
    location          VARCHAR(500),
    description       TEXT,
    status            VARCHAR(50)  NOT NULL DEFAULT 'ETUDE',
    start_date        DATE,
    planned_end_date  DATE,
    actual_end_date   DATE,
    created_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ===== AFFECTATIONS utilisateurs <-> projets =====
CREATE TABLE project_assignments (
    id          BIGSERIAL   PRIMARY KEY,
    project_id  BIGINT      NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users(id)    ON DELETE CASCADE,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (project_id, user_id)
);

-- ===== INTERVENANTS (contacts par projet) =====
CREATE TABLE intervenants (
    id         BIGSERIAL    PRIMARY KEY,
    project_id BIGINT       NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    role       VARCHAR(100) NOT NULL,
    company    VARCHAR(255),
    email      VARCHAR(255),
    phone      VARCHAR(50),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ===== INDEX =====
CREATE INDEX idx_projects_status         ON projects(status);
CREATE INDEX idx_projects_project_number ON projects(project_number);
CREATE INDEX idx_projects_created_at     ON projects(created_at DESC);

CREATE INDEX idx_project_assignments_project_id ON project_assignments(project_id);
CREATE INDEX idx_project_assignments_user_id    ON project_assignments(user_id);

CREATE INDEX idx_intervenants_project_id ON intervenants(project_id);
