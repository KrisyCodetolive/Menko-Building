# Guide Upload Fichiers — Menko Building API

> Phase 3 — Documents techniques et topographiques

---

## Résumé du flux

```
1. POST /api/v1/projects/{projectId}/documents   →  upload multipart  →  DocumentResponse (id, version, etc.)
2. GET  /api/v1/projects/{projectId}/documents   →  liste documents
3. POST /api/v1/documents/{id}/download-token    →  { token, expiresAt }
4. GET  /api/v1/documents/download?token=...     →  stream binaire (public)
5. DELETE /api/v1/documents/{id}                 →  suppression définitive
```

---

## 1. Upload d'un document

### Endpoint
```
POST /api/v1/projects/{projectId}/documents
Authorization: Bearer <accessToken>
Content-Type: multipart/form-data
```

### Champs multipart

| Champ | Type | Requis | Description |
|---|---|---|---|
| `file` | Part (binaire) | Oui | Fichier à uploader |
| `documentType` | String | Oui | Type parmi les valeurs autorisées |
| `parentDocumentId` | Long | Non | ID du document dont c'est une nouvelle version |

### Types de documents valides

| Valeur | Signification |
|---|---|
| `PLAN_MISSION` | Plan de mission du projet |
| `CARTE_SITE` | Carte et localisation du site |
| `EXTRAIT_TOPO` | Extrait topographique |
| `COTATION` | Plans de cotation |
| `RELEVE_TECHNIQUE` | Relevé technique |

### Formats acceptés

| MIME Type | Extension | Description |
|---|---|---|
| `application/pdf` | `.pdf` | Documents PDF |
| `image/jpeg` | `.jpg`, `.jpeg` | Images JPEG |
| `image/png` | `.png` | Images PNG |
| `image/gif` | `.gif` | Images GIF |
| `image/webp` | `.webp` | Images WebP |
| `image/vnd.dwg` / `image/x-dwg` | `.dwg` | Plans AutoCAD |

> **Important :** La validation MIME est faite par lecture des **magic bytes** du fichier (pas seulement l'extension).  
> Un PDF renommé en `.jpg` sera **rejeté** avec `UNSUPPORTED_FILE_TYPE` (HTTP 415).

### Exemple JavaScript — upload simple

```javascript
async function uploadDocument(projectId, file, documentType) {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("documentType", documentType);

  const response = await fetch(`${API_BASE}/projects/${projectId}/documents`, {
    method: "POST",
    headers: {
      "Authorization": `Bearer ${accessToken}`
      // NE PAS définir Content-Type — le browser le set avec le multipart boundary
    },
    body: formData
  });

  const data = await response.json();
  if (!data.success) throw new Error(data.error.message);
  return data.data; // DocumentResponse
}
```

### Exemple JavaScript — nouvelle version d'un document existant

```javascript
async function uploadNewVersion(projectId, file, documentType, parentDocumentId) {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("documentType", documentType);
  formData.append("parentDocumentId", String(parentDocumentId));

  const response = await fetch(`${API_BASE}/projects/${projectId}/documents`, {
    method: "POST",
    headers: { "Authorization": `Bearer ${accessToken}` },
    body: formData
  });

  const data = await response.json();
  if (!data.success) throw new Error(data.error.message);
  return data.data; // version incrémentée automatiquement
}
```

### Réponse 201 — DocumentResponse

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

> `storedName` et `storagePath` sont intentionnellement absents de la réponse (détails internes de stockage).

---

## 2. Lister les documents d'un projet

```javascript
const response = await fetch(`${API_BASE}/projects/${projectId}/documents`, {
  headers: { "Authorization": `Bearer ${accessToken}` }
});
const { data: documents } = await response.json();
// documents = tableau de DocumentSummaryResponse, trié par createdAt DESC
```

**DocumentSummaryResponse :** `id`, `projectId`, `originalName`, `documentType`, `mimeType`, `fileSize`, `version`, `status`, `createdAt`  
(sans `parentDocumentId` ni `uploadedByUserId` — utiliser le détail pour ces champs)

---

## 3. Télécharger un document

Le téléchargement se fait en **deux étapes** pour sécuriser l'accès.

### Étape 1 — Obtenir un token temporaire (Bearer requis)

```javascript
const response = await fetch(`${API_BASE}/documents/${docId}/download-token`, {
  method: "POST",
  headers: { "Authorization": `Bearer ${accessToken}` }
});
const { data: { token, expiresAt } } = await response.json();
```

### Étape 2 — Télécharger via le token (public)

#### Ouvrir dans un nouvel onglet (déclenchement navigateur)
```javascript
window.open(`${API_BASE}/documents/download?token=${token}`, "_blank");
```

#### Téléchargement programmatique (forcer le save-as)
```javascript
async function downloadDocument(token, filename) {
  const response = await fetch(`${API_BASE}/documents/download?token=${token}`);
  if (!response.ok) {
    const data = await response.json();
    throw new Error(data.error.message);
  }
  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}
```

#### Afficher inline (ex. PDF dans un iframe)
```javascript
const objectUrl = `${API_BASE}/documents/download?token=${token}`;
document.getElementById("pdf-viewer").src = objectUrl;
// Le token est single-use : l'URL ne peut être utilisée qu'une seule fois
```

### Règles du token de téléchargement

| Propriété | Valeur |
|---|---|
| TTL | 30 minutes |
| Usage | Single-use (invalidé après le 1er téléchargement) |
| Longueur | 64 caractères hex |
| Stockage serveur | SHA-256 en base (le token brut n'est jamais stocké) |

> Le token doit être utilisé **immédiatement** après génération.  
> Après utilisation ou expiration : `INVALID_DOWNLOAD_TOKEN` (HTTP 401).

---

## 4. Versioning de documents

Chaque document a un numéro de `version` (entier, commence à 1).

Pour uploader une v2 d'un document existant :
1. Récupérer `id` du document v1
2. Uploader avec `parentDocumentId = id_v1`
3. Le serveur calcule automatiquement `version = parent.version + 1`

La liste d'un projet retourne **toutes les versions** — le frontend doit regrouper par `parentDocumentId` si nécessaire pour afficher l'historique.

---

## 5. Gestion des erreurs upload

```javascript
async function handleUploadError(data) {
  switch (data.error.code) {
    case "UNSUPPORTED_FILE_TYPE":
      showError("Format de fichier non autorisé. Formats acceptés : PDF, JPEG, PNG, GIF, WebP, DWG.");
      break;
    case "VALIDATION_ERROR":
      // data.error.details contient les champs invalides
      data.error.details.forEach(detail => showFieldError(detail));
      break;
    case "DOCUMENT_NOT_FOUND":
      showError("Document parent introuvable — vérifier parentDocumentId.");
      break;
    case "STORAGE_ERROR":
      showError("Erreur serveur lors de l'enregistrement du fichier. Contacter le support.");
      break;
    default:
      showError(data.error.message);
  }
}
```

---

## 6. Codes d'erreur — Documents

| Code | HTTP | Cause |
|---|---|---|
| `DOCUMENT_NOT_FOUND` | 404 | Document introuvable par ID |
| `INVALID_DOWNLOAD_TOKEN` | 401 | Token inconnu, expiré ou déjà utilisé |
| `UNSUPPORTED_FILE_TYPE` | 415 | MIME type non autorisé (détecté par magic bytes) |
| `STORAGE_ERROR` | 500 | Erreur lecture/écriture sur le stockage serveur |
