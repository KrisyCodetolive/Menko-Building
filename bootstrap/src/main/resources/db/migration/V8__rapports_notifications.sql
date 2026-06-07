-- Phase 7 : Nouvelles permissions

INSERT INTO permissions (name, description) VALUES
('NOTIFICATION_READ', 'Recevoir et consulter les notifications in-app'),
('DASHBOARD_READ',    'Accéder au tableau de bord et aux KPIs globaux');

-- NOTIFICATION_READ → tous les rôles actifs
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE p.name = 'NOTIFICATION_READ';

-- DASHBOARD_READ → ADMIN, DIRECTION, RESPONSABLE_PROJET
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE p.name = 'DASHBOARD_READ'
  AND r.name IN ('ADMIN', 'DIRECTION', 'RESPONSABLE_PROJET');

-- Phase 7 : Notifications in-app

CREATE TABLE notifications (
    id         BIGSERIAL    PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type       VARCHAR(50)  NOT NULL,
    titre      VARCHAR(255) NOT NULL,
    message    TEXT         NOT NULL,
    project_id BIGINT       REFERENCES projects(id) ON DELETE SET NULL,
    lue        BOOLEAN      NOT NULL DEFAULT false,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_lue    ON notifications(user_id, lue);
CREATE INDEX idx_notifications_created_at  ON notifications(created_at DESC);
CREATE INDEX idx_notifications_project     ON notifications(project_id);
