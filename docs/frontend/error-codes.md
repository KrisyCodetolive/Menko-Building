# Codes d'erreur — Menko Building API

Tous les codes d'erreur sont dans le champ `error.code` de la réponse :
```json
{
  "success": false,
  "error": {
    "code":    "ERROR_CODE_HERE",
    "message": "Message lisible pour l'utilisateur",
    "details": [],
    "path":    "/api/v1/...",
    "requestId": "uuid"
  }
}
```

---

## Codes globaux (toutes les requêtes)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `VALIDATION_ERROR` | 400 | Un ou plusieurs champs invalides — voir `error.details[]` | Afficher les erreurs de champ |
| `UNAUTHORIZED` | 401 | Token absent, expiré ou invalide | Rafraîchir le token ou rediriger vers login |
| `ACCESS_DENIED` | 403 | Permission insuffisante pour cette action | Afficher "Accès refusé" |
| `RESOURCE_NOT_FOUND` | 404 | Ressource générique introuvable | Afficher 404 |
| `RATE_LIMIT_EXCEEDED` | 429 | Trop de requêtes | Afficher délai d'attente |
| `INTERNAL_ERROR` | 500 | Erreur serveur interne | Signaler à l'équipe backend |

---

## Authentification

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `INVALID_CREDENTIALS` | 401 | Email ou mot de passe incorrect | Message générique (ne pas préciser lequel) |
| `ACCOUNT_DISABLED` | 401 | Compte désactivé | "Compte désactivé — contacter l'administrateur" |
| `ACCOUNT_LOCKED` | 401 | Compte verrouillé (5 échecs) | "Trop de tentatives — réessayer dans 30 min" |
| `INVALID_REFRESH_TOKEN` | 401 | Refresh token inconnu, expiré ou révoqué | Rediriger vers login |
| `INVALID_RESET_TOKEN` | 400 | Token de réinitialisation expiré (TTL 1h) ou invalide | Proposer de re-demander un lien |

---

## Utilisateurs

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `USER_NOT_FOUND` | 404 | Utilisateur introuvable par ID | Afficher erreur 404 |
| `EMAIL_ALREADY_EXISTS` | 409 | Email déjà utilisé par un autre compte | "Cet email est déjà utilisé" |
| `INVALID_PASSWORD` | 400 | Règles de complexité non respectées | Afficher les règles de mot de passe |
| `ROLE_NOT_FOUND` | 404 | Rôle inexistant | Vérifier la liste des rôles valides |

---

## Format du champ `error.details[]`

Pour les erreurs de validation (`VALIDATION_ERROR`), le champ `details` est un tableau d'objets :

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Données invalides",
    "details": [
      {
        "field":   "email",
        "message": "Format d'email invalide"
      },
      {
        "field":   "password",
        "message": "Le mot de passe doit contenir au moins 8 caractères"
      }
    ]
  }
}
```

**Utilisation recommandée :**
```javascript
if (data.error.code === 'VALIDATION_ERROR') {
  data.error.details.forEach(({ field, message }) => {
    setFieldError(field, message);
  });
}
```

---

## Règles de complexité du mot de passe

Les règles appliquées côté serveur (retournées avec `INVALID_PASSWORD`) :
- Minimum **8 caractères**
- Au moins **1 lettre majuscule**
- Au moins **1 chiffre**

---

## Projets & Intervenants (Phase 2)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `PROJECT_NOT_FOUND` | 404 | Projet introuvable par ID | Afficher erreur 404 |
| `INTERVENANT_NOT_FOUND` | 404 | Intervenant introuvable | Afficher erreur 404 |

---

## Documents (Phase 3)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `DOCUMENT_NOT_FOUND` | 404 | Document introuvable par ID | Afficher erreur 404 |
| `INVALID_DOWNLOAD_TOKEN` | 401 | Token de téléchargement inconnu, expiré ou déjà utilisé | Re-générer un token via `POST /documents/{id}/download-token` |
| `UNSUPPORTED_FILE_TYPE` | 415 | MIME type non autorisé (PDF, JPEG, PNG, GIF, WebP, DWG uniquement) | Afficher les formats acceptés |
| `STORAGE_ERROR` | 500 | Erreur lecture/écriture sur le stockage serveur | Signaler à l'équipe backend |

---

## Devis & Facturation (Phase 4)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `DEVIS_NOT_FOUND` | 404 | Devis introuvable par ID | Afficher erreur 404 |
| `DEVIS_WORKFLOW_INVALID` | 409 | Transition de statut non autorisée, ou modification/suppression d'un devis non BROUILLON | Afficher les transitions autorisées (voir FRONTEND_CONTRACT.md) |
| `FACTURE_NOT_FOUND` | 404 | Facture introuvable par ID | Afficher erreur 404 |
| `CONFLICT` | 409 | Une facture existe déjà pour ce devis | "Ce devis a déjà été facturé" |

---

## DQE — Détail Quantitatif Estimatif (Phase 4)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `DQE_NOT_FOUND` | 404 | Version DQE introuvable par ID | Afficher erreur 404 |

---

## Planning (Phase 5)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `PLANNING_NOT_FOUND` | 404 | Phase de planning introuvable par ID | Afficher erreur 404 |

---

## Matériaux (Phase 5)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `MATERIAL_NOT_FOUND` | 404 | Matériau introuvable par ID | Afficher erreur 404 |
| `CONTROLE_NOT_FOUND` | 404 | Contrôle de matériau introuvable par ID | Afficher erreur 404 |

---

## Logistique & Livraisons (Phase 6)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `SUPPLIER_NOT_FOUND` | 404 | Fournisseur introuvable par ID | Afficher erreur 404 |
| `DELIVERY_NOT_FOUND` | 404 | Bon de livraison introuvable par ID | Afficher erreur 404 |
| `DELIVERY_LINE_NOT_FOUND` | 404 | Ligne de bon de livraison introuvable par ID | Afficher erreur 404 |
| `DELIVERY_WORKFLOW_ERROR` | 409 | Transition de statut invalide, ou tentative de modifier/supprimer un bon non PLANIFIEE | Afficher les transitions autorisées |

---

## Notifications (Phase 7)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `NOTIFICATION_NOT_FOUND` | 404 | Notification introuvable par ID ou n'appartient pas à l'utilisateur connecté | Afficher erreur 404, rafraîchir la liste |

---

## Webhooks (Phase 8)

| Code | HTTP | Description | Action recommandée |
|---|---|---|---|
| `WEBHOOK_NOT_FOUND` | 404 | Webhook introuvable par ID | Afficher erreur 404, rafraîchir la liste |
