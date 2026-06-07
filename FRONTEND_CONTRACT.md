# FRONTEND CONTRACT — Menko Building API
> Document vivant — mis à jour à chaque phase

**Base URL :** `http://localhost:8080/api/v1`
**Version :** Phase 10 (v1.0.0) — Release finale
**Swagger UI :** `http://localhost:8080/swagger-ui.html`
**OpenAPI JSON :** `http://localhost:8080/v3/api-docs`

---

## Format uniforme de toutes les réponses

### Succès simple
```json
{
  "success": true,
  "message": "Opération réussie",
  "data": {},
  "timestamp": "2025-01-15T10:30:00Z",
  "requestId": "550e8400-e29b-41d4-a716-446655440000"
}
```

### Succès paginé
```json
{
  "success": true,
  "data": {
    "content": [],
    "page": 0,
    "size": 20,
    "totalElements": 150,
    "totalPages": 8,
    "first": true,
    "last": false
  }
}
```

### Erreur
```json
{
  "success": false,
  "error": {
    "code": "PROJECT_NOT_FOUND",
    "message": "Message lisible par l'utilisateur",
    "details": [],
    "timestamp": "2025-01-15T10:30:00Z",
    "path": "/api/v1/...",
    "requestId": "550e8400-e29b-41d4-a716-446655440000"
  }
}
```

---

## Module Authentification — `/api/v1/auth`

### POST /api/v1/auth/login
**Auth :** Aucune  
**Rate limit :** 10 req/min par IP

**Request :**
```json
{
  "email": "admin@menko-building.com",
  "password": "Admin@123"
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "message": "Connexion réussie",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "a3f7b1c2d4e5...",
    "expiresInSeconds": 900,
    "user": {
      "id": 1,
      "email": "admin@menko-building.com",
      "firstName": "Admin",
      "lastName": "System",
      "role": "ADMIN"
    }
  }
}
```

**Erreurs possibles :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Email invalide ou champs manquants |
| 401 | `INVALID_CREDENTIALS` | Email inconnu ou mot de passe incorrect |
| 401 | `ACCOUNT_DISABLED` | Compte désactivé par un admin |
| 401 | `ACCOUNT_LOCKED` | 5 échecs — compte verrouillé 30 min |
| 429 | `RATE_LIMIT_EXCEEDED` | Trop de tentatives |

**Règles métier :**
- Après 5 tentatives échouées → compte verrouillé 30 min
- Le message d'erreur ne distingue pas "email inconnu" de "mauvais mot de passe" (sécurité)

---

### POST /api/v1/auth/refresh
**Auth :** Aucune

**Request :**
```json
{
  "refreshToken": "a3f7b1c2d4e5..."
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "b4g8c2d3e6f7...",
    "expiresInSeconds": 900
  }
}
```

**Erreurs possibles :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 401 | `INVALID_REFRESH_TOKEN` | Token inconnu, expiré ou révoqué |

**Règles métier :**
- Rotation automatique : l'ancien refresh token est invalidé, un nouveau est retourné
- Le frontend doit stocker le **nouveau** refresh token à chaque appel

---

### POST /api/v1/auth/logout
**Auth :** Bearer (access token requis)

**Request :**
```json
{
  "refreshToken": "a3f7b1c2d4e5..."
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "message": "Déconnexion réussie"
}
```

**Erreurs possibles :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 401 | `UNAUTHORIZED` | Access token absent ou invalide |

---

### POST /api/v1/auth/forgot-password
**Auth :** Aucune  
**Rate limit :** 3 req/15min par IP

**Request :**
```json
{
  "email": "user@menko-building.com"
}
```

**Réponse 200 (toujours — ne révèle pas si l'email existe) :**
```json
{
  "success": true,
  "message": "Si cet email est connu, un lien de réinitialisation a été envoyé"
}
```

---

### POST /api/v1/auth/reset-password
**Auth :** Aucune

**Request :**
```json
{
  "token": "uuid-reset-token-reçu-par-email",
  "newPassword": "NouveauPass@123"
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "message": "Mot de passe réinitialisé avec succès"
}
```

**Erreurs possibles :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `INVALID_RESET_TOKEN` | Token inconnu ou expiré (TTL 1h) |
| 400 | `INVALID_PASSWORD` | Règles de complexité non respectées |

**Règles mot de passe :**
- Minimum 8 caractères
- Au moins 1 majuscule
- Au moins 1 chiffre

---

## Module Utilisateurs — `/api/v1/users`

> Tous ces endpoints requièrent un Bearer token.  
> La plupart requièrent la permission `USER_MANAGE` (rôle `ADMIN`).

### GET /api/v1/users/me
**Auth :** Bearer  
**Permission :** Tout utilisateur authentifié

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "email": "admin@menko-building.com",
    "firstName": "Admin",
    "lastName": "System",
    "fullName": "Admin System",
    "role": "ADMIN",
    "active": true,
    "locked": false,
    "failedLoginCount": 0,
    "lastLoginAt": "2025-01-15T10:30:00Z",
    "createdAt": "2025-01-01T00:00:00Z"
  }
}
```

---

### GET /api/v1/users
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Paramètres de requête :**
```
?search=jean       # filtre sur firstName, lastName, email
?active=true       # filtre par statut actif/inactif
?page=0&size=20    # pagination
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "email": "admin@menko-building.com",
        "firstName": "Admin",
        "lastName": "System",
        "fullName": "Admin System",
        "role": "ADMIN",
        "active": true,
        "locked": false,
        "failedLoginCount": 0,
        "lastLoginAt": "2025-01-15T10:30:00Z",
        "createdAt": "2025-01-01T00:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

---

### GET /api/v1/users/{id}
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Réponse 200 :** Même structure que `UserResponse` ci-dessus.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `USER_NOT_FOUND` | Identifiant inconnu |

---

### POST /api/v1/users
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Request :**
```json
{
  "email": "nouveau@menko.com",
  "password": "Test@1234",
  "firstName": "Jean",
  "lastName": "Dupont",
  "roleName": "CHEF_CHANTIER"
}
```

**Valeurs valides pour `roleName` :**
- `ADMIN`
- `RESPONSABLE_PROJET`
- `CHEF_CHANTIER`
- `RESPONSABLE_LOGISTIQUE`
- `DIRECTION`

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Utilisateur créé avec succès",
  "data": { /* UserResponse */ }
}
```

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Champs invalides (email, password, etc.) |
| 400 | `INVALID_PASSWORD` | Règles de complexité non respectées |
| 404 | `ROLE_NOT_FOUND` | roleName inconnu |
| 409 | `EMAIL_ALREADY_EXISTS` | Email déjà utilisé |

---

### PUT /api/v1/users/{id}
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Request :**
```json
{
  "firstName": "Marie",
  "lastName": "Martin",
  "roleName": "RESPONSABLE_PROJET",
  "active": true
}
```
> Tous les champs sont optionnels — seuls les champs renseignés sont mis à jour (sauf `active` : null = inchangé).

**Réponse 200 :** `UserResponse` mis à jour.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `USER_NOT_FOUND` | Identifiant inconnu |
| 404 | `ROLE_NOT_FOUND` | roleName inconnu |

---

### DELETE /api/v1/users/{id}
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Réponse 204 :** Aucun body.

**Règles métier :**
- Désactivation logique uniquement — les données sont conservées
- Tous les refresh tokens de l'utilisateur sont révoqués immédiatement

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `USER_NOT_FOUND` | Identifiant inconnu |

---

### POST /api/v1/users/{id}/unlock
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Réponse 200 :**
```json
{
  "success": true,
  "message": "Compte déverrouillé avec succès"
}
```

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `USER_NOT_FOUND` | Identifiant inconnu |

---

### GET /api/v1/users/{id}/login-history
**Auth :** Bearer  
**Permission :** `USER_MANAGE`

**Paramètres :**
```
?page=0&size=20
```

**Réponse 200 :** `PaginatedResponse<AuditLogResponse>`
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "userId": 1,
        "action": "LOGIN",
        "ipAddress": "192.168.1.1",
        "userAgent": "Mozilla/5.0...",
        "success": true,
        "details": null,
        "createdAt": "2025-01-15T10:30:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 5,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

**Valeurs possibles de `action` :** `LOGIN`, `LOGIN_FAILED`, `LOGOUT`, `PASSWORD_RESET_REQUEST`, `PASSWORD_RESET_SUCCESS`

---

## Module Audit — `/api/v1/audit`

### GET /api/v1/audit
**Auth :** Bearer  
**Permission :** `AUDIT_LOG_READ`

**Paramètres de requête :**
```
?userId=1                             # filtre par utilisateur
?action=LOGIN_FAILED                  # filtre par type d'action
?dateFrom=2025-01-01T00:00:00Z        # ISO-8601 UTC
?dateTo=2025-01-31T23:59:59Z          # ISO-8601 UTC
?success=false                        # filtre par succès/échec
?page=0&size=20
```

**Réponse 200 :** `PaginatedResponse<AuditLogResponse>` (même structure que login-history)

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Format date invalide (attendu ISO-8601) |
| 403 | `ACCESS_DENIED` | Permission AUDIT_LOG_READ manquante |

---

## Codes d'erreur globaux

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Bean Validation — voir `error.details[]` |
| 401 | `UNAUTHORIZED` | Token absent, expiré ou invalide |
| 403 | `ACCESS_DENIED` | Permission insuffisante |
| 404 | `RESOURCE_NOT_FOUND` | Ressource générique introuvable |
| 409 | `CONFLICT` | Contrainte unicité génériques |
| 429 | `RATE_LIMIT_EXCEEDED` | Trop de requêtes |
| 500 | `INTERNAL_ERROR` | Erreur interne — signaler à l'équipe backend |

---

## Authentification — Résumé flux

```
1. POST /api/v1/auth/login  →  { accessToken (15min), refreshToken (7j) }
2. Header sur chaque requête :  Authorization: Bearer <accessToken>
3. Si 401 UNAUTHORIZED       →  POST /api/v1/auth/refresh { refreshToken }
                                →  Stocker le NOUVEAU refreshToken retourné
4. Logout                    →  POST /api/v1/auth/logout (access + refreshToken)
```

---

## Pagination — Convention standard

```
GET /api/v1/users?page=0&size=20&search=jean&active=true
```

- `page` : commence à `0` (zéro-based)
- `size` : max `100` (limité côté serveur)
- Tri par défaut : `createdAt DESC`

---

## Module Projets — `/api/v1/projects`

> Tous ces endpoints requièrent un Bearer token.

### GET /api/v1/projects
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Isolation :** Les `CHEF_CHANTIER` et `RESPONSABLE_LOGISTIQUE` ne voient que les projets auxquels ils sont affectés.

**Paramètres :**
```
?search=chantier          # filtre sur name et clientName
?status=EN_COURS          # ETUDE | EN_COURS | SUSPENDU | TERMINE | ANNULE
?page=0&size=20
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "projectNumber": "PRJ-2025-0001",
        "name": "Construction Centre Commercial Nord",
        "clientName": "Groupe Immobilier SA",
        "location": "Abidjan, Cocody",
        "status": "EN_COURS",
        "startDate": "2025-01-15",
        "plannedEndDate": "2025-12-31",
        "createdAt": "2025-01-10T08:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 5,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

---

### GET /api/v1/projects/{id}
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Isolation :** CHEF_CHANTIER/RESPONSABLE_LOGISTIQUE → 403 si non affecté

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "projectNumber": "PRJ-2025-0001",
    "name": "Construction Centre Commercial Nord",
    "clientName": "Groupe Immobilier SA",
    "location": "Abidjan, Cocody",
    "description": "Construction d'un centre commercial de 3 niveaux",
    "status": "EN_COURS",
    "startDate": "2025-01-15",
    "plannedEndDate": "2025-12-31",
    "actualEndDate": null,
    "createdByUserId": 1,
    "assignedUserIds": [2, 5, 7],
    "assignedUsersCount": 3,
    "createdAt": "2025-01-10T08:00:00Z",
    "updatedAt": "2025-03-01T10:00:00Z"
  }
}
```

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 403 | `ACCESS_DENIED` | CHEF_CHANTIER/RESPONSABLE_LOGISTIQUE non affecté |
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |

---

### POST /api/v1/projects
**Auth :** Bearer  
**Permission :** `PROJECT_WRITE`

**Request :**
```json
{
  "name":           "Construction Centre Commercial Nord",
  "clientName":     "Groupe Immobilier SA",
  "location":       "Abidjan, Cocody",
  "description":    "Description optionnelle",
  "startDate":      "2025-01-15",
  "plannedEndDate": "2025-12-31"
}
```

**Réponse 201 :** `ProjectResponse` complet (voir GET /{id})

**Règles métier :**
- Numéro de projet généré automatiquement : `PRJ-AAAA-NNNN`
- Statut initial : `ETUDE`

---

### PUT /api/v1/projects/{id}
**Auth :** Bearer  
**Permission :** `PROJECT_WRITE`

**Request (tous champs optionnels) :**
```json
{
  "name":            "Nouveau nom",
  "clientName":      "Nouveau client",
  "location":        "Nouvelle localisation",
  "description":     "Description mise à jour",
  "status":          "EN_COURS",
  "startDate":       "2025-02-01",
  "plannedEndDate":  "2025-11-30",
  "actualEndDate":   null
}
```

**Valeurs valides pour `status` :** `ETUDE`, `EN_COURS`, `SUSPENDU`, `TERMINE`, `ANNULE`

**Réponse 200 :** `ProjectResponse` mis à jour

---

### DELETE /api/v1/projects/{id}
**Auth :** Bearer  
**Permission :** `PROJECT_DELETE`

**Réponse 204 :** Aucun body. Suppression en cascade (affectations, intervenants).

---

### POST /api/v1/projects/{id}/assign
**Auth :** Bearer  
**Permission :** `PROJECT_WRITE`

**Request :**
```json
{ "userId": 5 }
```

**Réponse 200 :**
```json
{ "success": true, "message": "Utilisateur affecté au projet" }
```

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |
| 404 | `USER_NOT_FOUND` | Utilisateur introuvable |

---

### DELETE /api/v1/projects/{id}/assign/{userId}
**Auth :** Bearer  
**Permission :** `PROJECT_WRITE`

**Réponse 204 :** Aucun body.

---

## Module Intervenants — `/api/v1/projects/{projectId}/intervenants`

### GET /api/v1/projects/{projectId}/intervenants
**Auth :** Bearer  
**Permission :** `INTERVENANT_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "projectId": 1,
      "firstName": "Kouamé",
      "lastName": "Bamba",
      "fullName": "Kouamé Bamba",
      "role": "CONTROLEUR_TECHNIQUE",
      "company": "Bureau Contrôle XYZ",
      "email": "k.bamba@bctrl.com",
      "phone": "+225 01 02 03 04",
      "createdAt": "2025-01-15T09:00:00Z"
    }
  ]
}
```

---

### GET /api/v1/projects/{projectId}/intervenants/{id}
**Auth :** Bearer  
**Permission :** `INTERVENANT_READ`

**Réponse 200 :** Même structure que l'objet dans la liste.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `INTERVENANT_NOT_FOUND` | Intervenant introuvable |

---

### POST /api/v1/projects/{projectId}/intervenants
**Auth :** Bearer  
**Permission :** `INTERVENANT_WRITE`

**Request :**
```json
{
  "firstName": "Kouamé",
  "lastName":  "Bamba",
  "role":      "CONTROLEUR_TECHNIQUE",
  "company":   "Bureau Contrôle XYZ",
  "email":     "k.bamba@bctrl.com",
  "phone":     "+225 01 02 03 04"
}
```

**Valeurs valides pour `role` :**  
`CHEF_CHANTIER`, `RESPONSABLE_LOGISTIQUE`, `CONTROLEUR_TECHNIQUE`, `INTERLOCUTEUR_CLIENT`, `AUTRE`

**Réponse 201 :** `IntervenantResponse` complet

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Champs invalides |
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |

---

### DELETE /api/v1/projects/{projectId}/intervenants/{id}
**Auth :** Bearer  
**Permission :** `INTERVENANT_WRITE`

**Réponse 204 :** Aucun body.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `INTERVENANT_NOT_FOUND` | Intervenant introuvable |

---

## Module Documents — Phase 3

> Tous ces endpoints requièrent un Bearer token, sauf `GET /api/v1/documents/download` (le token est la credential).

### Formats de fichiers acceptés

| Format | MIME Type | Extension |
|---|---|---|
| PDF | `application/pdf` | `.pdf` |
| JPEG | `image/jpeg` | `.jpg`, `.jpeg` |
| PNG | `image/png` | `.png` |
| GIF | `image/gif` | `.gif` |
| WebP | `image/webp` | `.webp` |
| AutoCAD DWG | `image/vnd.dwg`, `image/x-dwg`, `application/acad`, `application/x-autocad` | `.dwg` |

> La validation MIME est faite par détection des magic bytes (Apache Tika) — pas uniquement par l'extension.

### Types de documents

| Valeur | Description |
|---|---|
| `PLAN_MISSION` | Plan de mission du projet |
| `CARTE_SITE` | Carte et localisation du site |
| `EXTRAIT_TOPO` | Extrait topographique |
| `COTATION` | Plans de cotation |
| `RELEVE_TECHNIQUE` | Relevé technique |

---

### POST /api/v1/projects/{projectId}/documents
**Auth :** Bearer  
**Permission :** `DOCUMENT_UPLOAD`  
**Content-Type :** `multipart/form-data`

**Paramètres multipart :**

| Champ | Type | Requis | Description |
|---|---|---|---|
| `file` | `Part (fichier)` | Oui | Fichier binaire |
| `documentType` | `String` | Oui | Type parmi les valeurs ci-dessus |
| `parentDocumentId` | `Long` | Non | ID du document parent (versioning) |

**Exemple JavaScript :**
```javascript
const formData = new FormData();
formData.append("file", fileInput.files[0]);
formData.append("documentType", "PLAN_MISSION");
// formData.append("parentDocumentId", "42");  // optionnel — nouvelle version d'un doc existant

const response = await fetch(`${API_BASE}/projects/1/documents`, {
  method: "POST",
  headers: { "Authorization": `Bearer ${accessToken}` },
  // NE PAS mettre Content-Type — le browser le set avec le boundary multipart
  body: formData
});
```

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Document uploadé avec succès",
  "data": {
    "id": 10,
    "projectId": 1,
    "originalName": "plan_mission_v1.pdf",
    "documentType": "PLAN_MISSION",
    "mimeType": "application/pdf",
    "fileSize": 204800,
    "version": 1,
    "parentDocumentId": null,
    "status": "ACTIVE",
    "uploadedByUserId": 3,
    "createdAt": "2025-06-03T09:00:00Z"
  }
}
```

**Règles métier :**
- Si `parentDocumentId` est fourni : `version = parent.version + 1`
- Le `storedName` (UUID + extension) n'est **jamais** exposé dans la réponse
- Validation MIME par magic bytes — un PDF renommé en `.jpg` sera rejeté

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `documentType` absent ou invalide |
| 404 | `DOCUMENT_NOT_FOUND` | `parentDocumentId` introuvable |
| 415 | `UNSUPPORTED_FILE_TYPE` | MIME type non autorisé |
| 500 | `STORAGE_ERROR` | Erreur d'écriture sur disque |

---

### GET /api/v1/projects/{projectId}/documents
**Auth :** Bearer  
**Permission :** `DOCUMENT_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": [
    {
      "id": 10,
      "projectId": 1,
      "originalName": "plan_mission_v1.pdf",
      "documentType": "PLAN_MISSION",
      "mimeType": "application/pdf",
      "fileSize": 204800,
      "version": 1,
      "status": "ACTIVE",
      "createdAt": "2025-06-03T09:00:00Z"
    }
  ]
}
```

> Retourne une liste (non paginée). Triée par `createdAt DESC`.

---

### GET /api/v1/documents/{id}
**Auth :** Bearer  
**Permission :** `DOCUMENT_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "id": 10,
    "projectId": 1,
    "originalName": "plan_mission_v1.pdf",
    "documentType": "PLAN_MISSION",
    "mimeType": "application/pdf",
    "fileSize": 204800,
    "version": 1,
    "parentDocumentId": null,
    "status": "ACTIVE",
    "uploadedByUserId": 3,
    "createdAt": "2025-06-03T09:00:00Z"
  }
}
```

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DOCUMENT_NOT_FOUND` | Document introuvable |

---

### POST /api/v1/documents/{id}/download-token
**Auth :** Bearer  
**Permission :** `DOCUMENT_READ`

Génère un token de téléchargement temporaire à usage unique.

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "documentId": 10,
    "token": "a3f7b1c2d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1",
    "expiresAt": "2025-06-03T09:30:00Z"
  }
}
```

**Règles métier :**
- Token valable **30 minutes**
- Token à **usage unique** — invalidé après le premier téléchargement
- Longueur : 64 caractères hexadécimaux (32 bytes SecureRandom)

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DOCUMENT_NOT_FOUND` | Document introuvable |

---

### GET /api/v1/documents/download?token=...
**Auth :** Aucune (token = credential)  
**Public :** Oui

Télécharge le fichier physique via le token temporaire.

**Exemple :**
```javascript
// Étape 1 — Obtenir le token (requiert Bearer)
const { data: { token } } = await apiCall(`/documents/${docId}/download-token`, { method: "POST" });

// Étape 2 — Télécharger (sans Bearer, lien direct possible)
window.open(`${API_BASE}/documents/download?token=${token}`, "_blank");

// Ou programmatique (pour afficher dans le browser)
const response = await fetch(`${API_BASE}/documents/download?token=${token}`);
const blob = await response.blob();
const url = URL.createObjectURL(blob);
```

**Réponse 200 :**
- `Content-Type` : MIME du fichier (ex. `application/pdf`)
- `Content-Disposition` : `attachment; filename="plan_mission_v1.pdf"`
- Body : stream binaire

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 401 | `INVALID_DOWNLOAD_TOKEN` | Token inconnu, expiré ou déjà utilisé |

---

### DELETE /api/v1/documents/{id}
**Auth :** Bearer  
**Permission :** `DOCUMENT_DELETE`

**Réponse 200 :**
```json
{
  "success": true,
  "message": "Document supprimé avec succès"
}
```

**Règles métier :**
- Supprime le fichier physique sur disque ET l'entrée en base
- Action irréversible — action loguée dans l'audit

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DOCUMENT_NOT_FOUND` | Document introuvable |
| 500 | `STORAGE_ERROR` | Erreur suppression fichier sur disque |

---

### Résumé endpoints Phase 3 — Documents

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `POST` | `/api/v1/projects/{projectId}/documents` | `DOCUMENT_UPLOAD` | Upload multipart |
| `GET` | `/api/v1/projects/{projectId}/documents` | `DOCUMENT_READ` | Liste par projet |
| `GET` | `/api/v1/documents/{id}` | `DOCUMENT_READ` | Détail |
| `POST` | `/api/v1/documents/{id}/download-token` | `DOCUMENT_READ` | Générer token temporaire |
| `GET` | `/api/v1/documents/download?token=` | **Public** | Téléchargement par token |
| `DELETE` | `/api/v1/documents/{id}` | `DOCUMENT_DELETE` | Suppression |

---

## Module Devis — Phase 4 — `/api/v1/devis`

> Tous ces endpoints requièrent un Bearer token.

### Statuts de devis

| Valeur | Description |
|---|---|
| `BROUILLON` | État initial — modifiable |
| `ENVOYE` | Envoyé au client — non modifiable |
| `VALIDE` | Validé — peut générer une facture |
| `REFUSE` | Refusé par le client |

**Transitions autorisées :**
- `BROUILLON` → `ENVOYE`
- `ENVOYE` → `VALIDE`
- `ENVOYE` → `REFUSE`

---

### GET /api/v1/devis
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Paramètres de requête :**
```
?projectId=1          # filtre par projet
?statut=BROUILLON     # BROUILLON | ENVOYE | VALIDE | REFUSE
?page=0&size=20
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "devisNumber": "DEV-2026-0001",
        "projectId": 1,
        "clientName": "Groupe Immobilier SA",
        "description": "Travaux de gros œuvre — Phase 1",
        "montantHt": 15000000.00,
        "tauxTva": 18.00,
        "montantTtc": 17700000.00,
        "statut": "BROUILLON",
        "createdByUserId": 2,
        "createdAt": "2026-06-04T08:00:00Z",
        "updatedAt": "2026-06-04T08:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 3,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

---

### GET /api/v1/devis/{id}
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Réponse 200 :** Même structure que l'objet dans la liste ci-dessus.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DEVIS_NOT_FOUND` | Devis introuvable |

---

### POST /api/v1/devis
**Auth :** Bearer  
**Permission :** `DEVIS_WRITE`

**Request :**
```json
{
  "projectId":   1,
  "clientName":  "Groupe Immobilier SA",
  "description": "Travaux de gros œuvre — Phase 1",
  "montantHt":   15000000.00,
  "tauxTva":     18.00
}
```

**Contraintes de validation :**
- `projectId` : requis
- `clientName` : requis, max 200 caractères
- `description` : optionnel, max 2000 caractères
- `montantHt` : requis, ≥ 0.00
- `tauxTva` : optionnel, entre 0.00 et 100.00

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Devis créé avec succès",
  "data": { /* DevisResponse */ }
}
```

**Règles métier :**
- Numéro de devis généré automatiquement : `DEV-AAAA-NNNN`
- Statut initial : `BROUILLON`
- `montantTtc = montantHt × (1 + tauxTva / 100)` — calculé automatiquement

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Champs invalides |
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |

---

### PUT /api/v1/devis/{id}
**Auth :** Bearer  
**Permission :** `DEVIS_WRITE`

**Request (tous champs optionnels) :**
```json
{
  "clientName":  "Nouveau client",
  "description": "Description mise à jour",
  "montantHt":   18000000.00,
  "tauxTva":     18.00
}
```

**Règles métier :** Modification uniquement si statut `BROUILLON`.

**Réponse 200 :** `DevisResponse` mis à jour.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DEVIS_NOT_FOUND` | Devis introuvable |
| 409 | `DEVIS_WORKFLOW_INVALID` | Devis non en statut BROUILLON |

---

### PATCH /api/v1/devis/{id}/statut
**Auth :** Bearer  
**Permission :** `DEVIS_VALIDATE`

**Request :**
```json
{
  "statut": "ENVOYE"
}
```

**Réponse 200 :** `DevisResponse` avec le nouveau statut.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Valeur de statut inconnue |
| 404 | `DEVIS_NOT_FOUND` | Devis introuvable |
| 409 | `DEVIS_WORKFLOW_INVALID` | Transition de statut non autorisée |

---

### DELETE /api/v1/devis/{id}
**Auth :** Bearer  
**Permission :** `DEVIS_WRITE`

**Réponse 204 :** Aucun body.

**Règles métier :** Suppression uniquement si statut `BROUILLON`.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DEVIS_NOT_FOUND` | Devis introuvable |
| 409 | `DEVIS_WORKFLOW_INVALID` | Devis non en statut BROUILLON |

---

### GET /api/v1/devis/{id}/export/pdf
**Auth :** Bearer  
**Permission :** `REPORT_EXPORT_PDF`

**Réponse 200 :**
- `Content-Type` : `application/pdf`
- `Content-Disposition` : `attachment; filename="devis-DEV-2026-0001.pdf"`
- Body : stream binaire PDF

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DEVIS_NOT_FOUND` | Devis introuvable |

---

### Résumé endpoints Devis

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/devis` | `PROJECT_READ` | Liste paginée |
| `GET` | `/api/v1/devis/{id}` | `PROJECT_READ` | Détail |
| `POST` | `/api/v1/devis` | `DEVIS_WRITE` | Créer |
| `PUT` | `/api/v1/devis/{id}` | `DEVIS_WRITE` | Modifier (BROUILLON uniquement) |
| `PATCH` | `/api/v1/devis/{id}/statut` | `DEVIS_VALIDATE` | Changer statut |
| `DELETE` | `/api/v1/devis/{id}` | `DEVIS_WRITE` | Supprimer (BROUILLON uniquement) |
| `GET` | `/api/v1/devis/{id}/export/pdf` | `REPORT_EXPORT_PDF` | Export PDF |

---

## Module Factures — Phase 4 — `/api/v1/factures`

> Tous ces endpoints requièrent un Bearer token.

### Statuts de paiement

| Valeur | Description |
|---|---|
| `ATTENTE` | Aucun paiement reçu |
| `PARTIEL` | Paiements partiels — montant non atteint |
| `PAYE` | Montant total encaissé |

---

### GET /api/v1/factures
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Paramètres de requête :**
```
?projectId=1            # filtre par projet
?devisId=2              # filtre par devis source
?statutPaiement=ATTENTE # ATTENTE | PARTIEL | PAYE
?page=0&size=20
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "factureNumber": "FAC-2026-0001",
        "devisId": 1,
        "projectId": 1,
        "montantHt": 15000000.00,
        "tauxTva": 18.00,
        "montantTtc": 17700000.00,
        "statutPaiement": "ATTENTE",
        "createdByUserId": 2,
        "createdAt": "2026-06-04T10:00:00Z",
        "updatedAt": "2026-06-04T10:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

---

### GET /api/v1/factures/{id}
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Réponse 200 :** Même structure que l'objet dans la liste.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `FACTURE_NOT_FOUND` | Facture introuvable |

---

### POST /api/v1/factures/from-devis/{devisId}
**Auth :** Bearer  
**Permission :** `FACTURE_GENERATE`  
**Body :** Aucun

Génère une facture depuis un devis validé.

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Facture générée avec succès",
  "data": { /* FactureResponse */ }
}
```

**Règles métier :**
- Le devis doit être au statut `VALIDE`
- Une seule facture par devis (unicité enforced)
- Numéro de facture généré automatiquement : `FAC-AAAA-NNNN`
- Les montants (HT, TVA, TTC) sont copiés depuis le devis

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DEVIS_NOT_FOUND` | Devis introuvable |
| 409 | `DEVIS_WORKFLOW_INVALID` | Devis non au statut VALIDE |
| 409 | `CONFLICT` | Une facture existe déjà pour ce devis |

---

### POST /api/v1/factures/{id}/paiements
**Auth :** Bearer  
**Permission :** `FACTURE_GENERATE`

**Request :**
```json
{
  "montant":      5000000.00,
  "datePaiement": "2026-06-10",
  "reference":    "VIR-2026-0042"
}
```

**Contraintes de validation :**
- `montant` : requis, ≥ 0.01
- `datePaiement` : requis, format `YYYY-MM-DD`
- `reference` : optionnel, max 100 caractères

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Paiement enregistré",
  "data": {
    "id": 1,
    "factureId": 1,
    "montant": 5000000.00,
    "datePaiement": "2026-06-10",
    "reference": "VIR-2026-0042",
    "createdByUserId": 2,
    "createdAt": "2026-06-04T14:00:00Z"
  }
}
```

**Règles métier :**
- Statut mis à jour automatiquement : `ATTENTE` → `PARTIEL` → `PAYE`
- `PARTIEL` si cumul des paiements < `montantTtc`
- `PAYE` si cumul ≥ `montantTtc`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `FACTURE_NOT_FOUND` | Facture introuvable |

---

### GET /api/v1/factures/{id}/paiements
**Auth :** Bearer  
**Permission :** `PROJECT_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "factureId": 1,
      "montant": 5000000.00,
      "datePaiement": "2026-06-10",
      "reference": "VIR-2026-0042",
      "createdByUserId": 2,
      "createdAt": "2026-06-04T14:00:00Z"
    }
  ]
}
```

---

### GET /api/v1/factures/{id}/export/pdf
**Auth :** Bearer  
**Permission :** `REPORT_EXPORT_PDF`

**Réponse 200 :**
- `Content-Type` : `application/pdf`
- `Content-Disposition` : `attachment; filename="facture-FAC-2026-0001.pdf"`
- Body : stream binaire PDF

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `FACTURE_NOT_FOUND` | Facture introuvable |

---

### Résumé endpoints Factures

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/factures` | `PROJECT_READ` | Liste paginée |
| `GET` | `/api/v1/factures/{id}` | `PROJECT_READ` | Détail |
| `POST` | `/api/v1/factures/from-devis/{devisId}` | `FACTURE_GENERATE` | Générer depuis devis VALIDE |
| `POST` | `/api/v1/factures/{id}/paiements` | `FACTURE_GENERATE` | Enregistrer un paiement |
| `GET` | `/api/v1/factures/{id}/paiements` | `PROJECT_READ` | Liste des paiements |
| `GET` | `/api/v1/factures/{id}/export/pdf` | `REPORT_EXPORT_PDF` | Export PDF |

---

## Module DQE — Phase 4 — `/api/v1/dqe`

> Tous ces endpoints requièrent un Bearer token.

### Unités de mesure disponibles

| Valeur | Signification |
|---|---|
| `M2` | Mètre carré |
| `M3` | Mètre cube |
| `ML` | Mètre linéaire |
| `U` | Unité |
| `KG` | Kilogramme |
| `T` | Tonne |
| `L` | Litre |
| `H` | Heure |
| `J` | Jour |
| `FF` | Forfait |

---

### GET /api/v1/dqe/current?projectId={id}
**Auth :** Bearer  
**Permission :** `DQE_READ`

Retourne la version DQE active (`isCurrent = true`) d'un projet.

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "id": 3,
    "projectId": 1,
    "versionNumber": 3,
    "budgetTotal": 45750000.00,
    "notes": "Révision suite à modification plans béton",
    "isCurrent": true,
    "createdByUserId": 2,
    "createdAt": "2026-06-04T09:00:00Z",
    "lignes": [
      {
        "id": 12,
        "dqeVersionId": 3,
        "reference": "GO-001",
        "description": "Béton armé fondations",
        "quantiteEstimee": 250.000,
        "unite": "M3",
        "prixUnitaire": 85000.00,
        "coutTotal": 21250000.00,
        "ordre": 1,
        "createdAt": "2026-06-04T09:00:00Z",
        "updatedAt": "2026-06-04T09:00:00Z"
      }
    ]
  }
}
```

---

### GET /api/v1/dqe/history?projectId={id}
**Auth :** Bearer  
**Permission :** `DQE_READ`

Retourne toutes les versions DQE d'un projet (avec leurs lignes).

**Réponse 200 :** `List<DQEVersionResponse>` — même structure que ci-dessus.

---

### GET /api/v1/dqe/{versionId}
**Auth :** Bearer  
**Permission :** `DQE_READ`

**Réponse 200 :** `DQEVersionResponse` complet avec ses lignes.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DQE_NOT_FOUND` | Version DQE introuvable |

---

### POST /api/v1/dqe
**Auth :** Bearer  
**Permission :** `DQE_WRITE`

Crée une nouvelle version DQE pour un projet (incrémente le numéro de version).

**Request :**
```json
{
  "projectId": 1,
  "notes":     "Révision suite à modification des plans"
}
```

**Contraintes :**
- `projectId` : requis
- `notes` : optionnel, max 1000 caractères

**Réponse 201 :**
```json
{
  "success": true,
  "message": "DQE créée",
  "data": {
    "id": 4,
    "projectId": 1,
    "versionNumber": 4,
    "budgetTotal": 0.00,
    "notes": "Révision suite à modification des plans",
    "isCurrent": true,
    "createdByUserId": 2,
    "createdAt": "2026-06-04T10:00:00Z",
    "lignes": []
  }
}
```

**Règles métier :**
- L'ancienne version active (`isCurrent = true`) est désactivée automatiquement
- La nouvelle version démarre sans lignes — les ajouter avec `POST /{versionId}/lignes`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |

---

### POST /api/v1/dqe/{versionId}/lignes
**Auth :** Bearer  
**Permission :** `DQE_WRITE`

**Request :**
```json
{
  "reference":       "GO-001",
  "description":     "Béton armé fondations",
  "quantiteEstimee": 250.000,
  "unite":           "M3",
  "prixUnitaire":    85000.00,
  "ordre":           1
}
```

**Contraintes :**
- `reference` : requis, max 100 caractères
- `description` : requis, max 500 caractères
- `quantiteEstimee` : requis, ≥ 0.001
- `unite` : requis (valeur parmi le tableau ci-dessus)
- `prixUnitaire` : requis, ≥ 0.00
- `ordre` : requis, ≥ 1

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Ligne ajoutée",
  "data": { /* LigneDQEResponse */ }
}
```

**Règles métier :** `budgetTotal` de la version est recalculé automatiquement.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `DQE_NOT_FOUND` | Version DQE introuvable |

---

### PUT /api/v1/dqe/lignes/{ligneId}
**Auth :** Bearer  
**Permission :** `DQE_WRITE`

**Request (tous champs optionnels) :**
```json
{
  "reference":       "GO-001-REV",
  "description":     "Béton armé fondations (révisé)",
  "quantiteEstimee": 280.000,
  "unite":           "M3",
  "prixUnitaire":    87000.00,
  "ordre":           1
}
```

**Réponse 200 :** `LigneDQEResponse` mis à jour. `budgetTotal` recalculé.

---

### DELETE /api/v1/dqe/lignes/{ligneId}
**Auth :** Bearer  
**Permission :** `DQE_WRITE`

**Réponse 204 :** Aucun body. `budgetTotal` recalculé.

---

### GET /api/v1/dqe/{versionId}/export/excel
**Auth :** Bearer  
**Permission :** `DQE_READ`

**Réponse 200 :**
- `Content-Type` : `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
- `Content-Disposition` : `attachment; filename="dqe-v3.xlsx"`
- Body : stream binaire Excel (.xlsx)

---

### POST /api/v1/dqe/import?projectId={id}
**Auth :** Bearer  
**Permission :** `DQE_WRITE`  
**Content-Type :** `multipart/form-data`

Importe une DQE depuis un fichier Excel (.xlsx) et crée une nouvelle version.

**Paramètres multipart :**

| Champ | Type | Requis | Description |
|---|---|---|---|
| `file` | `Part (fichier)` | Oui | Fichier .xlsx au format export DQE |

**Paramètre URL :**
- `projectId` : requis

**Exemple JavaScript :**
```javascript
const formData = new FormData();
formData.append("file", fileInput.files[0]);

const response = await fetch(`${API_BASE}/dqe/import?projectId=1`, {
  method: "POST",
  headers: { "Authorization": `Bearer ${accessToken}` },
  body: formData
});
```

**Réponse 201 :** `DQEVersionResponse` de la nouvelle version créée.

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Fichier absent ou projectId manquant |
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |

---

### Résumé endpoints DQE

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/dqe/current?projectId=` | `DQE_READ` | Version active |
| `GET` | `/api/v1/dqe/history?projectId=` | `DQE_READ` | Toutes les versions |
| `GET` | `/api/v1/dqe/{versionId}` | `DQE_READ` | Détail version |
| `POST` | `/api/v1/dqe` | `DQE_WRITE` | Créer/réviser DQE |
| `POST` | `/api/v1/dqe/{versionId}/lignes` | `DQE_WRITE` | Ajouter une ligne |
| `PUT` | `/api/v1/dqe/lignes/{ligneId}` | `DQE_WRITE` | Modifier une ligne |
| `DELETE` | `/api/v1/dqe/lignes/{ligneId}` | `DQE_WRITE` | Supprimer une ligne |
| `GET` | `/api/v1/dqe/{versionId}/export/excel` | `DQE_READ` | Export Excel |
| `POST` | `/api/v1/dqe/import?projectId=` | `DQE_WRITE` | Import Excel multipart |

---

---

# Phase 5 — Planning & Matériaux

---

## Module 6 — Planning d'exécution

### Types de phase (`PhaseType`)

| Valeur | Description |
|---|---|
| `GROS_OEUVRE` | Fondations, structure, béton |
| `SECOND_OEUVRE` | Menuiseries, réseaux, cloisons |
| `FINITIONS` | Peintures, revêtements, nettoyage |
| `CUSTOM` | Phase personnalisée |

### `PlanningPhaseResponse`

```json
{
  "id": 1,
  "projectId": 1,
  "nom": "Fondations",
  "type": "GROS_OEUVRE",
  "dateDebut": "2026-07-01",
  "dateFinPrevue": "2026-09-30",
  "dateFinReelle": null,
  "responsableId": 3,
  "avancement": 45,
  "description": "Coulage des fondations et dallage",
  "ordre": 1,
  "enRetard": false,
  "createdAt": "2026-06-04T10:00:00Z",
  "updatedAt": "2026-06-04T10:00:00Z"
}
```

**Règle `enRetard` :** `true` si `avancement < 100` et `dateFinPrevue < today`.

---

### `GET /api/v1/projects/{projectId}/planning`

**Permission :** `PLANNING_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": [
    { /* PlanningPhaseResponse trié par ordre ASC */ }
  ]
}
```

Données structurées Gantt-ready : `dateDebut`, `dateFinPrevue`, `avancement` prêts à être consommés par une librairie Gantt frontend.

---

### `POST /api/v1/projects/{projectId}/planning`

**Permission :** `PLANNING_WRITE`

**Corps :**
```json
{
  "nom": "Fondations",
  "type": "GROS_OEUVRE",
  "dateDebut": "2026-07-01",
  "dateFinPrevue": "2026-09-30",
  "responsableId": 3,
  "description": "Coulage fondations et dallage",
  "ordre": 1
}
```

**Réponse 201 :** `PlanningPhaseResponse`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Champs obligatoires manquants |
| 404 | `PROJECT_NOT_FOUND` | Projet introuvable |

---

### `PUT /api/v1/planning/{id}`

**Permission :** `PLANNING_WRITE`

**Corps :** tous les champs de `CreatePhaseRequest` + `dateFinReelle`

**Réponse 200 :** `PlanningPhaseResponse`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `PLANNING_NOT_FOUND` | Phase introuvable |

---

### `PATCH /api/v1/planning/{id}/avancement`

**Permission :** `PLANNING_WRITE`

**Corps :**
```json
{ "avancement": 75 }
```

Valeur entre 0 et 100. Le flag `enRetard` est recalculé automatiquement.

**Réponse 200 :** `PlanningPhaseResponse`

---

### `DELETE /api/v1/planning/{id}`

**Permission :** `PLANNING_WRITE`

**Réponse 204** (pas de body)

---

### Résumé endpoints Planning

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/projects/{projectId}/planning` | `PLANNING_READ` | Planning complet (Gantt-ready) |
| `POST` | `/api/v1/projects/{projectId}/planning` | `PLANNING_WRITE` | Créer une phase |
| `PUT` | `/api/v1/planning/{id}` | `PLANNING_WRITE` | Mettre à jour une phase |
| `PATCH` | `/api/v1/planning/{id}/avancement` | `PLANNING_WRITE` | Avancement 0–100 |
| `DELETE` | `/api/v1/planning/{id}` | `PLANNING_WRITE` | Supprimer une phase |

---

## Module 7 — Suivi des matériaux

### Unités (`Unite`)

| Valeur | Description |
|---|---|
| `M2` | Mètre carré |
| `M3` | Mètre cube |
| `ML` | Mètre linéaire |
| `U` | Unité |
| `KG` | Kilogramme |
| `T` | Tonne |
| `L` | Litre |
| `H` | Heure |
| `J` | Journée |
| `FORFAIT` | Forfait |

### `MateriauResponse`

```json
{
  "id": 1,
  "projectId": 1,
  "reference": "MAT-BET-001",
  "description": "Béton armé B25",
  "quantiteDeclaree": 300.000,
  "quantiteRestante": 180.500,
  "unite": "M3",
  "seuilAlerte": 50.000,
  "alerteSeuilBas": false,
  "createdAt": "2026-06-04T10:00:00Z",
  "updatedAt": "2026-06-10T14:00:00Z"
}
```

**Règle `alerteSeuilBas` :** `true` si `quantiteRestante <= seuilAlerte`.

### `MateriauUtilisationResponse`

```json
{
  "id": 1,
  "materiauId": 1,
  "quantite": 25.500,
  "dateUtilisation": "2026-06-10",
  "notes": "Coulage dalle RDC zone A",
  "enregistrePar": 3,
  "createdAt": "2026-06-10T14:00:00Z"
}
```

---

### `GET /api/v1/projects/{projectId}/materiaux`

**Permission :** `MATERIAL_READ`

**Réponse 200 :** liste de `MateriauResponse` triée par `reference ASC`, avec `alerteSeuilBas` calculé.

---

### `GET /api/v1/materiaux/{id}`

**Permission :** `MATERIAL_READ`

**Réponse 200 :** `MateriauResponse`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `MATERIAL_NOT_FOUND` | Matériau introuvable |

---

### `POST /api/v1/projects/{projectId}/materiaux`

**Permission :** `MATERIAL_WRITE`

**Corps :**
```json
{
  "reference": "MAT-BET-001",
  "description": "Béton armé B25",
  "quantiteDeclaree": 300.000,
  "unite": "M3",
  "seuilAlerte": 50.000
}
```

`quantiteRestante` est initialisée à `quantiteDeclaree`. `seuilAlerte` est optionnel.

**Réponse 201 :** `MateriauResponse`

---

### `PUT /api/v1/materiaux/{id}`

**Permission :** `MATERIAL_WRITE`

**Corps :** mêmes champs que la création (tous optionnels, null = inchangé).

Si `quantiteDeclaree` change, `quantiteRestante` est recalculée : `nouvelleDéclarée − Σ(utilisations)`.

**Réponse 200 :** `MateriauResponse`

---

### `DELETE /api/v1/materiaux/{id}`

**Permission :** `MATERIAL_WRITE`

**Réponse 204** (pas de body). Supprime aussi les utilisations liées (CASCADE).

---

### `POST /api/v1/materiaux/{id}/utilisations`

**Permission :** `MATERIAL_WRITE`

**Corps :**
```json
{
  "quantite": 25.500,
  "dateUtilisation": "2026-06-10",
  "notes": "Coulage dalle RDC zone A"
}
```

`enregistrePar` est rempli automatiquement depuis le JWT. `quantiteRestante` du matériau est décrémentée automatiquement.

**Réponse 201 :** `MateriauUtilisationResponse`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `quantite` ≤ 0 |
| 404 | `MATERIAL_NOT_FOUND` | Matériau introuvable |

---

### `GET /api/v1/materiaux/{id}/utilisations`

**Permission :** `MATERIAL_READ`

**Réponse 200 :** liste de `MateriauUtilisationResponse` triée par `dateUtilisation DESC`.

---

### Résumé endpoints Matériaux

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/projects/{projectId}/materiaux` | `MATERIAL_READ` | Liste matériaux + alertes |
| `GET` | `/api/v1/materiaux/{id}` | `MATERIAL_READ` | Détail matériau |
| `POST` | `/api/v1/projects/{projectId}/materiaux` | `MATERIAL_WRITE` | Déclarer un matériau |
| `PUT` | `/api/v1/materiaux/{id}` | `MATERIAL_WRITE` | Mettre à jour |
| `DELETE` | `/api/v1/materiaux/{id}` | `MATERIAL_WRITE` | Supprimer |
| `POST` | `/api/v1/materiaux/{id}/utilisations` | `MATERIAL_WRITE` | Enregistrer une utilisation |
| `GET` | `/api/v1/materiaux/{id}/utilisations` | `MATERIAL_READ` | Historique utilisations |

---

## Module 8 — Contrôle des matériaux

### Statuts (`ControleStatut`)

| Valeur | Description |
|---|---|
| `EN_ATTENTE` | Contrôle programmé, résultat en attente |
| `CONFORME` | Matériau conforme aux spécifications |
| `NON_CONFORME` | Matériau non conforme — action requise |

### `ControleMateriauResponse`

```json
{
  "id": 1,
  "projectId": 1,
  "materiauId": 1,
  "controleurId": 4,
  "typeMateriau": "Béton armé B25 — Fondations",
  "dateControle": "2026-06-15",
  "observations": "Résistance conforme à 28 jours. Aucune anomalie.",
  "statut": "CONFORME",
  "createdAt": "2026-06-15T09:00:00Z",
  "updatedAt": "2026-06-15T09:00:00Z"
}
```

---

### `GET /api/v1/projects/{projectId}/controles`

**Permission :** `MATERIAL_READ`

**Réponse 200 :** liste de `ControleMateriauResponse` triée par `dateControle DESC`.

---

### `GET /api/v1/controles/{id}`

**Permission :** `MATERIAL_READ`

**Réponse 200 :** `ControleMateriauResponse`

**Erreurs :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `CONTROLE_NOT_FOUND` | Contrôle introuvable |

---

### `POST /api/v1/projects/{projectId}/controles`

**Permission :** `MATERIAL_CONTROL_WRITE`

**Corps :**
```json
{
  "materiauId": 1,
  "controleurId": 4,
  "typeMateriau": "Béton armé B25 — Fondations",
  "dateControle": "2026-06-15",
  "observations": "Résistance conforme à 28 jours",
  "statut": "CONFORME"
}
```

`materiauId` est optionnel (contrôle non lié à un matériau du système). `statut` par défaut : `EN_ATTENTE`.

**Réponse 201 :** `ControleMateriauResponse`

---

### `PUT /api/v1/controles/{id}`

**Permission :** `MATERIAL_CONTROL_WRITE`

**Corps :** mêmes champs que la création sauf `materiauId` (tous optionnels).

**Réponse 200 :** `ControleMateriauResponse`

---

### `GET /api/v1/controles/{id}/export/pdf`

**Permission :** `REPORT_EXPORT_PDF`

**Réponse 200 :** `application/pdf` — rapport de contrôle PDF avec en-tête Menko Building, détails du contrôle et observations.

**Header :** `Content-Disposition: attachment; filename="controle-{id}.pdf"`

---

### Résumé endpoints Contrôles

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/projects/{projectId}/controles` | `MATERIAL_READ` | Liste contrôles |
| `GET` | `/api/v1/controles/{id}` | `MATERIAL_READ` | Détail contrôle |
| `POST` | `/api/v1/projects/{projectId}/controles` | `MATERIAL_CONTROL_WRITE` | Enregistrer contrôle |
| `PUT` | `/api/v1/controles/{id}` | `MATERIAL_CONTROL_WRITE` | Mettre à jour |
| `GET` | `/api/v1/controles/{id}/export/pdf` | `REPORT_EXPORT_PDF` | Export PDF rapport |

---

# Module 9 — Logistique & Livraisons (Phase 6)

---

## Fournisseurs

### `GET /api/v1/fournisseurs`

**Permission :** `DELIVERY_READ`

**Query params :**
- `search` (optionnel) — filtre par nom ou SIRET (insensible à la casse)
- `activeOnly` (optionnel, boolean) — filtre actif/inactif
- `page` (défaut 0), `size` (défaut 20)

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "nom": "Matériaux du Sud SARL",
        "siret": "12345678901234",
        "email": "contact@mat-sud.fr",
        "telephone": "04 91 00 00 00",
        "adresse": "12 rue des Entrepreneurs, 13001 Marseille",
        "notes": null,
        "active": true,
        "createdAt": "2026-06-04T10:00:00Z",
        "updatedAt": "2026-06-04T10:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 1, "totalPages": 1,
    "first": true, "last": true
  }
}
```

---

### `GET /api/v1/fournisseurs/{id}`

**Permission :** `DELIVERY_READ`

**Erreurs :** `SUPPLIER_NOT_FOUND` (404)

---

### `POST /api/v1/fournisseurs`

**Permission :** `DELIVERY_WRITE`

**Body :**
```json
{
  "nom":       "Matériaux du Sud SARL",
  "siret":     "12345678901234",
  "email":     "contact@mat-sud.fr",
  "telephone": "04 91 00 00 00",
  "adresse":   "12 rue des Entrepreneurs, 13001 Marseille",
  "notes":     null
}
```

**Contraintes :** `nom` obligatoire (max 200), `siret` unique (max 14), `email` format valide.

**Réponse 201 :** `FournisseurResponse`

---

### `PUT /api/v1/fournisseurs/{id}`

**Permission :** `DELIVERY_WRITE`

**Body :** même que POST + champ `active` (boolean) pour désactiver/réactiver.

**Erreurs :** `SUPPLIER_NOT_FOUND` (404)

---

### `DELETE /api/v1/fournisseurs/{id}`

**Permission :** `DELIVERY_WRITE`

**Réponse 204**

**Erreurs :** `SUPPLIER_NOT_FOUND` (404)

---

## Bons de Livraison

### `GET /api/v1/projects/{projectId}/livraisons`

**Permission :** `DELIVERY_READ`

**Query params :**
- `statut` (optionnel) — `PLANIFIEE`, `LIVREE`, `PARTIELLE`, `ANNULEE`
- `page`, `size`

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "projectId": 1,
        "fournisseurId": 2,
        "numero": "BL-2026-0001",
        "dateLivraisonPrevue": "2026-07-10",
        "dateLivraisonReelle": null,
        "statut": "PLANIFIEE",
        "notes": "Livraison ciment et sable",
        "createdBy": 3,
        "createdAt": "2026-06-04T10:00:00Z",
        "updatedAt": "2026-06-04T10:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 1, "totalPages": 1,
    "first": true, "last": true
  }
}
```

---

### `GET /api/v1/livraisons/{id}`

**Permission :** `DELIVERY_READ`

**Erreurs :** `DELIVERY_NOT_FOUND` (404)

---

### `POST /api/v1/projects/{projectId}/livraisons`

**Permission :** `DELIVERY_WRITE`

**Body :**
```json
{
  "fournisseurId":       2,
  "dateLivraisonPrevue": "2026-07-10",
  "notes":               "Livraison Lot A — matériaux fondations"
}
```

**Contraintes :** `fournisseurId` et `dateLivraisonPrevue` obligatoires.

**Réponse 201 :** `BonLivraisonResponse` avec `numero` généré (`BL-AAAA-NNNN`) et `statut: "PLANIFIEE"`

---

### `PUT /api/v1/livraisons/{id}`

**Permission :** `DELIVERY_WRITE`

**Contrainte métier :** uniquement si `statut == PLANIFIEE`

**Erreurs :** `DELIVERY_NOT_FOUND` (404), `DELIVERY_WORKFLOW_ERROR` (409)

---

### `PATCH /api/v1/livraisons/{id}/statut`

**Permission :** `DELIVERY_WRITE`

**Body :**
```json
{
  "statut": "LIVREE",
  "dateLivraisonReelle": "2026-07-10"
}
```

**Transitions autorisées depuis `PLANIFIEE` :**
- `PLANIFIEE → LIVREE` — livraison complète reçue
- `PLANIFIEE → PARTIELLE` — livraison partielle reçue
- `PLANIFIEE → ANNULEE` — livraison annulée

**Effet de bord :** Transition vers `LIVREE` ou `PARTIELLE` → pour chaque ligne avec `materiauId` non null et `quantiteRecue > 0`, le champ `quantiteRestante` du matériau est incrémenté automatiquement (`+= quantiteRecue`).

**Erreurs :** `DELIVERY_NOT_FOUND` (404), `DELIVERY_WORKFLOW_ERROR` (409)

---

### `DELETE /api/v1/livraisons/{id}`

**Permission :** `DELIVERY_WRITE`

**Contrainte :** uniquement si `statut == PLANIFIEE`

**Réponse 204**

**Erreurs :** `DELIVERY_NOT_FOUND` (404), `DELIVERY_WORKFLOW_ERROR` (409)

---

### `GET /api/v1/livraisons/{id}/lignes`

**Permission :** `DELIVERY_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "bonLivraisonId": 1,
      "materiauId": 3,
      "referenceMateriau": "CIM-325",
      "description": "Ciment Portland 325",
      "quantite": 10.0,
      "unite": "T",
      "quantiteRecue": 10.0,
      "createdAt": "2026-06-04T10:00:00Z"
    }
  ]
}
```

---

### `POST /api/v1/livraisons/{id}/lignes`

**Permission :** `DELIVERY_WRITE`

**Contrainte :** uniquement si `statut == PLANIFIEE`

**Body :**
```json
{
  "materiauId":        3,
  "referenceMateriau": "CIM-325",
  "description":       "Ciment Portland 325",
  "quantite":          10.0,
  "unite":             "T",
  "quantiteRecue":     0
}
```

**Règles :** `materiauId` optionnel — si fourni, la transition LIVREE/PARTIELLE mettra à jour le stock. `quantiteRecue` >= 0.

**Réponse 201 :** `LigneBonLivraisonResponse`

**Erreurs :** `DELIVERY_NOT_FOUND` (404), `DELIVERY_WORKFLOW_ERROR` (409)

---

### `DELETE /api/v1/livraisons/{id}/lignes/{ligneId}`

**Permission :** `DELIVERY_WRITE`

**Contrainte :** uniquement si bon en statut `PLANIFIEE`

**Réponse 204**

**Erreurs :** `DELIVERY_NOT_FOUND` (404), `DELIVERY_LINE_NOT_FOUND` (404), `DELIVERY_WORKFLOW_ERROR` (409)

---

### Résumé endpoints Logistique

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/fournisseurs` | `DELIVERY_READ` | Liste fournisseurs (paginé, filtrable) |
| `GET` | `/api/v1/fournisseurs/{id}` | `DELIVERY_READ` | Détail fournisseur |
| `POST` | `/api/v1/fournisseurs` | `DELIVERY_WRITE` | Créer fournisseur |
| `PUT` | `/api/v1/fournisseurs/{id}` | `DELIVERY_WRITE` | Mettre à jour fournisseur |
| `DELETE` | `/api/v1/fournisseurs/{id}` | `DELIVERY_WRITE` | Supprimer fournisseur |
| `GET` | `/api/v1/projects/{projectId}/livraisons` | `DELIVERY_READ` | Bons de livraison d'un projet |
| `GET` | `/api/v1/livraisons/{id}` | `DELIVERY_READ` | Détail bon de livraison |
| `POST` | `/api/v1/projects/{projectId}/livraisons` | `DELIVERY_WRITE` | Créer bon de livraison |
| `PUT` | `/api/v1/livraisons/{id}` | `DELIVERY_WRITE` | Modifier bon (statut PLANIFIEE) |
| `PATCH` | `/api/v1/livraisons/{id}/statut` | `DELIVERY_WRITE` | Changer statut (réception → stock auto) |
| `DELETE` | `/api/v1/livraisons/{id}` | `DELIVERY_WRITE` | Supprimer bon (statut PLANIFIEE) |
| `GET` | `/api/v1/livraisons/{id}/lignes` | `DELIVERY_READ` | Lignes d'un bon |
| `POST` | `/api/v1/livraisons/{id}/lignes` | `DELIVERY_WRITE` | Ajouter une ligne |
| `DELETE` | `/api/v1/livraisons/{id}/lignes/{ligneId}` | `DELIVERY_WRITE` | Supprimer une ligne |

---

## Module Notifications — `/api/v1/notifications`

### GET /api/v1/notifications
**Auth :** `NOTIFICATION_READ`

**Query params :** `?lue=true|false` (optionnel), `?page=0&size=20`

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": 1,
        "userId": 42,
        "projectId": 7,
        "type": "PHASE_RETARD",
        "titre": "Phase en retard",
        "message": "La phase GROS_OEUVRE du projet P-2025-0007 est en retard (avancement : 60%).",
        "lue": false,
        "createdAt": "2025-01-15T08:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 5,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

**Types de notification possibles :**
| Type | Déclencheur |
|---|---|
| `PHASE_RETARD` | Phase dont la date de fin prévue est dépassée et avancement < 100 % |
| `MATERIAU_SEUIL_BAS` | Matériau dont `quantiteRestante <= seuilAlerte` |
| `DEVIS_EN_ATTENTE` | Devis au statut `ENVOYE` depuis > 7 jours |
| `LIVRAISON_PLANIFIEE` | Bon de livraison en statut `PLANIFIEE` (rappel quotidien) |
| `SYSTEME` | Notification manuelle envoyée par le système |

---

### GET /api/v1/notifications/count-unread
**Auth :** `NOTIFICATION_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": { "unread": 3 }
}
```

---

### PATCH /api/v1/notifications/{id}/lire
**Auth :** `NOTIFICATION_READ`

**Réponse 200 :**
```json
{ "success": true, "message": "Notification marquée comme lue", "data": null }
```

**Erreurs :**
| Code | HTTP | Condition |
|---|---|---|
| `NOTIFICATION_NOT_FOUND` | 404 | ID inexistant ou n'appartient pas à l'utilisateur |

---

### PATCH /api/v1/notifications/lire-tout
**Auth :** `NOTIFICATION_READ`

**Réponse 200 :**
```json
{ "success": true, "message": "Toutes les notifications marquées comme lues", "data": null }
```

---

### GET /api/v1/notifications/stream *(SSE)*
**Auth :** `NOTIFICATION_READ`  
**Content-Type réponse :** `text/event-stream`

Connexion SSE persistante. Le serveur pousse un événement à chaque nouvelle notification créée pour l'utilisateur connecté (alertes scheduler 8h ou création manuelle).

**Format de l'événement reçu :**
```
data: {"id":12,"userId":42,"projectId":7,"type":"MATERIAU_SEUIL_BAS","titre":"Matériau en seuil bas","message":"...","lue":false,"createdAt":"2025-01-15T08:00:00Z"}
```

**Usage frontend :**
```javascript
const es = new EventSource(`${API_BASE}/notifications/stream`, {
  headers: { Authorization: `Bearer ${accessToken}` }
});
es.onmessage = (e) => {
  const notif = JSON.parse(e.data);
  // Afficher badge, toast, etc.
};
es.onerror = () => {
  // Reconnexion automatique gérée par le navigateur
  // Implémenter un backoff exponentiel si nécessaire
};
```

---

## Module Dashboard — `/api/v1/dashboard`

### GET /api/v1/dashboard/kpis
**Auth :** `DASHBOARD_READ` (ADMIN, DIRECTION, RESPONSABLE_PROJET)

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "projetsEnCours": 4,
    "projetsTermines": 12,
    "projetsEnEtude": 2,
    "projetsSuspendus": 1,
    "projetsAnnules": 0,
    "budgetTotalEngage": 1850000.00,
    "devisEnAttente": 3,
    "facturesImpayees": 7,
    "livraisonsPlanifiees": 5
  }
}
```

---

### GET /api/v1/dashboard/alertes
**Auth :** `DASHBOARD_READ`

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "materiauxEnAlerte": [
      {
        "id": 11,
        "projectId": 3,
        "reference": "BET-C25",
        "description": "Béton C25/30",
        "quantiteRestante": 2.5,
        "seuilAlerte": 5.0,
        "unite": "m3"
      }
    ],
    "phasesEnRetard": [
      {
        "id": 5,
        "projectId": 3,
        "nomPhase": "GROS_OEUVRE",
        "dateFin": "2025-01-10",
        "avancement": 65
      }
    ],
    "devisEnAttente": [
      {
        "id": 22,
        "numero": "DEV-2025-0022",
        "clientNom": "SCI Les Chênes",
        "montantTtc": 48000.00,
        "createdAt": "2025-01-05T10:00:00Z"
      }
    ],
    "livraisonsPlanifiees": [
      {
        "id": 8,
        "numero": "BL-2025-0008",
        "fournisseurNom": "Lafarge Matériaux",
        "projectId": 3,
        "dateLivraisonPrevue": "2025-01-16"
      }
    ]
  }
}
```

---

### GET /api/v1/dashboard/projets/{projectId}/avancement
**Auth :** `PROJECT_READ` ou `ADMIN`

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "projectId": 3,
    "avancementGlobal": 72,
    "nombrePhases": 5,
    "phasesTerminees": 3,
    "phasesEnRetard": 1
  }
}
```

---

## Module Rapports — `/api/v1/rapports`

**Auth :** `REPORT_EXPORT_PDF` ou `REPORT_EXPORT_EXCEL`

### Formats disponibles
| Valeur `{format}` | Content-Type | Extension |
|---|---|---|
| `pdf` | `application/pdf` | `.pdf` |
| `xlsx` | `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` | `.xlsx` |
| `csv` | `text/csv` | `.csv` |

### GET /api/v1/rapports/avancement/{projectId}/{format}
Rapport des phases du projet : nom phase, date début, date fin prévue, responsable, avancement %, statut.

**Réponse :** binaire avec header `Content-Disposition: attachment; filename="rapport_avancement_<id>.<ext>"`

---

### GET /api/v1/rapports/materiaux/{projectId}/{format}
Rapport des matériaux : référence, description, quantité déclarée, quantité utilisée, quantité restante, seuil alerte, unité.

**Réponse :** binaire avec header `Content-Disposition: attachment; filename="rapport_materiaux_<id>.<ext>"`

---

### GET /api/v1/rapports/livraisons/{projectId}/{format}
Rapport des livraisons : numéro BL, fournisseur, date prévue, statut, nombre de lignes.

**Réponse :** binaire avec header `Content-Disposition: attachment; filename="rapport_livraisons_<id>.<ext>"`

---

### GET /api/v1/rapports/financier/{projectId}/{format}
Rapport financier : liste des devis (numéro, client, montant HT/TTC, statut), liste des factures (numéro, montant, statut paiement).

**Réponse :** binaire avec header `Content-Disposition: attachment; filename="rapport_financier_<id>.<ext>"`

**Erreurs communes rapports :**
| Code | HTTP | Condition |
|---|---|---|
| `PROJECT_NOT_FOUND` | 404 | projectId inexistant |
| `VALIDATION_ERROR` | 400 | format non reconnu (attendu : pdf, xlsx, csv) |

---

## Module Webhooks — `/api/v1/webhooks` (Phase 8)
> Accessible uniquement au rôle `ADMIN`.

Les webhooks permettent de notifier un endpoint externe à chaque événement métier. Chaque livraison est signée HMAC-SHA256.

### POST /api/v1/webhooks
**Auth :** Bearer — rôle `ADMIN`

**Request :**
```json
{
  "name":   "ERP Intégration",
  "url":    "https://erp.menko.com/hooks/building",
  "events": ["project.created", "devis.validated", "livraison.received"],
  "secret": "mon-secret-32-chars-minimum-ici"
}
```

**Événements disponibles :**

| Événement | Déclencheur |
|---|---|
| `project.created` | Création d'un projet |
| `project.updated` | Modification d'un projet |
| `project.status_changed` | Changement de statut projet |
| `devis.validated` | Devis passé à `VALIDE` |
| `facture.paid` | Facture passée à `PAYE` |
| `materiau.low_stock` | Matériau sous seuil d'alerte |
| `livraison.received` | Livraison passée à `LIVREE` ou `PARTIELLE` |

**Réponse 201 :**
```json
{
  "success": true,
  "message": "Webhook créé",
  "data": {
    "id":        1,
    "name":      "ERP Intégration",
    "url":       "https://erp.menko.com/hooks/building",
    "events":    ["project.created", "devis.validated"],
    "active":    true,
    "createdBy": 1,
    "createdAt": "2026-06-05T10:00:00Z"
  }
}
```

**Règles métier :**
- Le `secret` doit contenir au moins 16 caractères — il est stocké hashé, jamais retourné en clair
- La liste `events` ne peut pas être vide
- L'URL doit commencer par `http://` ou `https://`

---

### GET /api/v1/webhooks
Paginé (`?page=0&size=20`). Retourne la liste des webhooks enregistrés.

---

### GET /api/v1/webhooks/{id}
Détail d'un webhook (sans le secret).

---

### PUT /api/v1/webhooks/{id}
Mise à jour partielle (tous les champs optionnels).

**Request :**
```json
{
  "name":   "Nouveau nom",
  "url":    "https://nouvelle-url.com/hook",
  "events": ["project.created"],
  "secret": "nouveau-secret-16-chars-min",
  "active": true
}
```

---

### DELETE /api/v1/webhooks/{id}
Supprime le webhook et son historique de livraisons.

---

### PUT /api/v1/webhooks/{id}/toggle?active=true|false
Active ou désactive un webhook sans modifier sa configuration.

---

### GET /api/v1/webhooks/{id}/deliveries
Historique paginé des tentatives de livraison pour ce webhook.

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id":             1,
        "webhookId":      1,
        "eventType":      "project.created",
        "responseStatus": 200,
        "responseBody":   "OK",
        "success":        true,
        "attemptCount":   1,
        "deliveredAt":    "2026-06-05T10:30:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 42, "totalPages": 3
  }
}
```

**Réception côté destinataire :**
```
POST https://erp.menko.com/hooks/building
Content-Type: application/json
X-Menko-Signature: sha256=<hmac-hex>
X-Menko-Event: project.created

{ "event": "project.created", "payload": { ... }, "timestamp": "2026-06-05T10:30:00Z" }
```

**Vérification de la signature (Node.js) :**
```javascript
const crypto = require('crypto');

function verifySignature(payload, signature, secret) {
  const expected = 'sha256=' + crypto
    .createHmac('sha256', secret)
    .update(JSON.stringify(payload))
    .digest('hex');
  return crypto.timingSafeEqual(Buffer.from(signature), Buffer.from(expected));
}
```

**Erreurs possibles :**

| Code HTTP | error.code | Cause |
|---|---|---|
| 404 | `WEBHOOK_NOT_FOUND` | Webhook introuvable par ID |
| 400 | `VALIDATION_ERROR` | Secret trop court, URL invalide, events vide |

---

## Module Audit — `/api/v1/audit` (Phase 8)

### GET /api/v1/audit/logs
**Auth :** Bearer — permission `AUDIT_LOG_READ` (ADMIN uniquement)

**Query params :**
```
?userId=1&entityType=Project&action=PROJECT_CREATED&dateFrom=2026-01-01T00:00:00Z&dateTo=2026-12-31T23:59:59Z&success=true&page=0&size=20
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id":         1,
        "userId":     1,
        "userEmail":  "admin@menko-building.com",
        "entityType": "Project",
        "entityId":   "42",
        "action":     "PROJECT_CREATED",
        "details":    "{ \"name\": \"Chantier Lot A\" }",
        "success":    true,
        "createdAt":  "2026-06-05T10:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 1250, "totalPages": 63
  }
}
```

---

### GET /api/v1/audit/users/{userId}/login-history
**Auth :** Bearer — permission `AUDIT_LOG_READ`

Retourne les événements `LOGIN` et `LOGIN_FAILED` pour un utilisateur donné, paginés.

---

## Index complet des endpoints (Phase 8)

| Méthode | URL | Permission | Description |
|---|---|---|---|
| `GET` | `/api/v1/notifications` | `NOTIFICATION_READ` | Liste notifications (paginé, filtre ?lue=) |
| `GET` | `/api/v1/notifications/count-unread` | `NOTIFICATION_READ` | Compteur notifications non lues |
| `PATCH` | `/api/v1/notifications/{id}/lire` | `NOTIFICATION_READ` | Marquer une notification comme lue |
| `PATCH` | `/api/v1/notifications/lire-tout` | `NOTIFICATION_READ` | Marquer toutes les notifications lues |
| `GET` | `/api/v1/notifications/stream` | `NOTIFICATION_READ` | Flux SSE temps réel |
| `GET` | `/api/v1/dashboard/kpis` | `DASHBOARD_READ` | KPIs globaux |
| `GET` | `/api/v1/dashboard/alertes` | `DASHBOARD_READ` | Alertes actives |
| `GET` | `/api/v1/dashboard/projets/{projectId}/avancement` | `PROJECT_READ` | Avancement d'un projet |
| `GET` | `/api/v1/rapports/avancement/{projectId}/{format}` | `REPORT_EXPORT_PDF` | Rapport avancement (pdf/xlsx/csv) |
| `GET` | `/api/v1/rapports/materiaux/{projectId}/{format}` | `REPORT_EXPORT_PDF` | Rapport matériaux (pdf/xlsx/csv) |
| `GET` | `/api/v1/rapports/livraisons/{projectId}/{format}` | `REPORT_EXPORT_PDF` | Rapport livraisons (pdf/xlsx/csv) |
| `GET` | `/api/v1/rapports/financier/{projectId}/{format}` | `REPORT_EXPORT_PDF` | Rapport financier (pdf/xlsx/csv) |
| `GET` | `/api/v1/audit/logs` | `AUDIT_LOG_READ` | Journal d'audit global (filtrable) |
| `GET` | `/api/v1/audit/users/{userId}/login-history` | `AUDIT_LOG_READ` | Historique connexions d'un utilisateur |
| `GET` | `/api/v1/webhooks` | `ROLE_ADMIN` | Lister les webhooks (paginé) |
| `GET` | `/api/v1/webhooks/{id}` | `ROLE_ADMIN` | Détail d'un webhook |
| `POST` | `/api/v1/webhooks` | `ROLE_ADMIN` | Créer un webhook |
| `PUT` | `/api/v1/webhooks/{id}` | `ROLE_ADMIN` | Modifier un webhook |
| `DELETE` | `/api/v1/webhooks/{id}` | `ROLE_ADMIN` | Supprimer un webhook |
| `PUT` | `/api/v1/webhooks/{id}/toggle` | `ROLE_ADMIN` | Activer / désactiver un webhook |
| `GET` | `/api/v1/webhooks/{id}/deliveries` | `ROLE_ADMIN` | Historique des livraisons d'un webhook |
