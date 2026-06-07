-- ============================================================
-- V2 — Données initiales : rôles, permissions, affectations
-- ============================================================

-- ===== RÔLES =====
INSERT INTO roles (name, description) VALUES
('ADMIN',                 'Administrateur système — accès total, création comptes'),
('RESPONSABLE_PROJET',    'Responsable de projets — création/gestion projets, validation documents'),
('CHEF_CHANTIER',         'Chef de chantier — suivi quotidien, matériaux, avancement'),
('RESPONSABLE_LOGISTIQUE','Responsable logistique — livraisons, stocks, bons de livraison'),
('DIRECTION',             'Direction — lecture rapports et tableau de bord global');

-- ===== PERMISSIONS (24) =====
INSERT INTO permissions (name, description) VALUES
('PROJECT_READ',         'Lire les projets'),
('PROJECT_WRITE',        'Créer et modifier les projets'),
('PROJECT_DELETE',       'Supprimer les projets'),
('DOCUMENT_UPLOAD',      'Uploader des documents techniques'),
('DOCUMENT_READ',        'Télécharger des documents techniques'),
('DOCUMENT_DELETE',      'Supprimer des documents'),
('DEVIS_WRITE',          'Créer et modifier les devis'),
('DEVIS_VALIDATE',       'Valider ou refuser les devis'),
('FACTURE_GENERATE',     'Générer des factures depuis un devis validé'),
('DQE_READ',             'Consulter le DQE'),
('DQE_WRITE',            'Modifier le DQE'),
('PLANNING_READ',        'Consulter le planning'),
('PLANNING_WRITE',       'Modifier le planning'),
('MATERIAL_READ',        'Consulter les matériaux'),
('MATERIAL_WRITE',       'Enregistrer les utilisations de matériaux'),
('MATERIAL_CONTROL_WRITE','Enregistrer les contrôles de matériaux'),
('DELIVERY_READ',        'Consulter les livraisons'),
('DELIVERY_WRITE',       'Créer et modifier les bons de livraison'),
('INTERVENANT_READ',     'Consulter les intervenants'),
('INTERVENANT_WRITE',    'Gérer les intervenants du projet'),
('REPORT_EXPORT_PDF',    'Exporter des rapports en PDF'),
('REPORT_EXPORT_EXCEL',  'Exporter des rapports en Excel'),
('AUDIT_LOG_READ',       'Consulter les logs d''audit'),
('USER_MANAGE',          'Gérer les comptes utilisateurs — ADMIN uniquement');

-- ===== RÔLE ADMIN — toutes les permissions =====
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.name = 'ADMIN';

-- ===== RÔLE RESPONSABLE_PROJET =====
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'PROJECT_READ', 'PROJECT_WRITE', 'PROJECT_DELETE',
    'DOCUMENT_UPLOAD', 'DOCUMENT_READ', 'DOCUMENT_DELETE',
    'DEVIS_WRITE', 'DEVIS_VALIDATE', 'FACTURE_GENERATE',
    'DQE_READ', 'DQE_WRITE',
    'PLANNING_READ', 'PLANNING_WRITE',
    'MATERIAL_READ',
    'INTERVENANT_READ', 'INTERVENANT_WRITE',
    'REPORT_EXPORT_PDF', 'REPORT_EXPORT_EXCEL'
)
WHERE r.name = 'RESPONSABLE_PROJET';

-- ===== RÔLE CHEF_CHANTIER =====
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'PROJECT_READ',
    'DOCUMENT_READ',
    'DQE_READ',
    'PLANNING_READ', 'PLANNING_WRITE',
    'MATERIAL_READ', 'MATERIAL_WRITE', 'MATERIAL_CONTROL_WRITE',
    'DELIVERY_READ',
    'INTERVENANT_READ'
)
WHERE r.name = 'CHEF_CHANTIER';

-- ===== RÔLE RESPONSABLE_LOGISTIQUE =====
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'PROJECT_READ',
    'DOCUMENT_READ',
    'MATERIAL_READ',
    'DELIVERY_READ', 'DELIVERY_WRITE',
    'INTERVENANT_READ',
    'REPORT_EXPORT_PDF'
)
WHERE r.name = 'RESPONSABLE_LOGISTIQUE';

-- ===== RÔLE DIRECTION =====
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'PROJECT_READ',
    'DOCUMENT_READ',
    'DQE_READ',
    'PLANNING_READ',
    'MATERIAL_READ',
    'DELIVERY_READ',
    'REPORT_EXPORT_PDF', 'REPORT_EXPORT_EXCEL',
    'AUDIT_LOG_READ'
)
WHERE r.name = 'DIRECTION';
