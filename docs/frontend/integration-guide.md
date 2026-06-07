# Guide d'Intégration Frontend — Menko Building API

**Version :** Phase 10 (v1.0.0) — Release finale  
**Dernière mise à jour :** Phase 8  
**Swagger UI :** `http://localhost:8080/swagger-ui.html`

---

## 4.1 Configuration de base

```javascript
const API_BASE = "http://localhost:8080/api/v1";

// Headers pour toutes les requêtes authentifiées
const authHeaders = (accessToken) => ({
  "Content-Type": "application/json",
  "Authorization": `Bearer ${accessToken}`
});
```

---

## 4.2 Cycle d'authentification

```
1. POST /api/v1/auth/login
   →  { accessToken (15min), refreshToken (7j), expiresInSeconds: 900, user: {...} }

2. Stocker accessToken en mémoire (pas localStorage — XSS)
   Stocker refreshToken en httpOnly cookie ou localStorage selon politique sécurité

3. Chaque requête → Header: Authorization: Bearer <accessToken>

4. Si réponse 401 avec error.code = "UNAUTHORIZED"
   →  POST /api/v1/auth/refresh { refreshToken }
   →  Stocker le NOUVEAU accessToken ET le NOUVEAU refreshToken (rotation)
   →  Rejouer la requête originale

5. Si refresh échoue (401 INVALID_REFRESH_TOKEN)
   →  Rediriger vers /login

6. Logout → POST /api/v1/auth/logout (avec accessToken + refreshToken)
            → Vider le stockage local → Rediriger vers /login
```

---

## 4.3 Format des réponses (toujours uniforme)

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
    "totalElements": 50,
    "totalPages": 3,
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
    "code":      "PROJECT_NOT_FOUND",
    "message":   "Projet introuvable",
    "details":   [],
    "path":      "/api/v1/projects/99",
    "requestId": "550e8400-e29b-41d4-a716-446655440000"
  }
}
```

---

## 4.4 Upload de fichiers — Phase 3

> Disponible en Phase 3 (Documents techniques). Documentation à venir.

```javascript
// Multipart pour upload document
const formData = new FormData();
formData.append("file",      file);
formData.append("type",      "PLAN_MISSION"); // CARTE_SITE | EXTRAIT_TOPO | COTATION | RELEVE_TECHNIQUE
formData.append("projectId", "42");

fetch(`${API_BASE}/documents`, {
  method:  "POST",
  headers: { "Authorization": `Bearer ${accessToken}` },
  // NE PAS mettre Content-Type ici — le navigateur le set automatiquement avec boundary
  body: formData
});
```

---

## 4.5 Gestion des erreurs côté frontend

```javascript
async function apiCall(url, options = {}) {
  const token = getAccessToken();
  const res = await fetch(`${API_BASE}${url}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { 'Authorization': `Bearer ${token}` } : {}),
      ...options.headers
    }
  });

  const data = await res.json();

  if (!data.success) {
    switch (data.error.code) {
      case 'UNAUTHORIZED':
        return refreshAndRetry(url, options);

      case 'INVALID_REFRESH_TOKEN':
        clearAuth();
        redirectToLogin();
        throw new Error('Session expirée');

      case 'ACCESS_DENIED':
        showToast('Accès refusé — permissions insuffisantes');
        throw new Error('ACCESS_DENIED');

      case 'VALIDATION_ERROR':
        // data.error.details[] contient les erreurs par champ
        throw { type: 'VALIDATION', details: data.error.details };

      case 'ACCOUNT_LOCKED':
        showToast('Compte verrouillé — réessayer dans 30 minutes');
        throw new Error('ACCOUNT_LOCKED');

      case 'ACCOUNT_DISABLED':
        showToast('Compte désactivé — contacter l\'administrateur');
        throw new Error('ACCOUNT_DISABLED');

      default:
        showToast(data.error.message || 'Une erreur est survenue');
        throw new Error(data.error.code);
    }
  }

  return data;
}
```

---

## 4.6 Pagination — Usage standard

```javascript
// Récupérer une page de résultats
const data = await apiCall(
  `/users?page=0&size=20&search=jean&active=true`
);

// data.data.content   → tableau des utilisateurs
// data.data.totalPages
// data.data.totalElements
// data.data.first / data.data.last → navigation
```

---

## 4.7 SSE (Notifications temps réel) — Phase 7

> Disponible en Phase 7. Documentation à venir.

```javascript
const es = new EventSource(`${API_BASE}/notifications/stream`, {
  headers: { 'Authorization': `Bearer ${accessToken}` }
});

es.onmessage = (e) => {
  const event = JSON.parse(e.data);
  // { type: "MATERIAL_LOW_STOCK", payload: {...} }
  handleNotification(event);
};

es.onerror = () => {
  es.close();
  // Reconnexion après 5s
  setTimeout(() => connectSSE(), 5000);
};
```

---

## Exemples d'appels complets — Phase 1

### Login
```javascript
const response = await fetch(`${API_BASE}/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({
    email:    'admin@menko-building.com',
    password: 'Admin@123'
  })
});
const data = await response.json();
// data.data.accessToken, data.data.refreshToken, data.data.user
```

### Récupérer mon profil
```javascript
const data = await apiCall('/users/me');
// data.data.id, data.data.email, data.data.role, ...
```

### Créer un utilisateur (ADMIN)
```javascript
const data = await apiCall('/users', {
  method: 'POST',
  body: JSON.stringify({
    email:     'jean.dupont@menko.com',
    password:  'Test@1234',
    firstName: 'Jean',
    lastName:  'Dupont',
    roleName:  'CHEF_CHANTIER'
  })
});
// HTTP 201 → data.data = UserResponse
```

### Lister les utilisateurs paginés
```javascript
const data = await apiCall('/users?page=0&size=20&search=dupont');
// data.data.content[] = UserResponse[]
// data.data.totalElements, data.data.totalPages
```

### Désactiver un utilisateur
```javascript
await fetch(`${API_BASE}/users/5`, {
  method:  'DELETE',
  headers: { 'Authorization': `Bearer ${accessToken}` }
});
// HTTP 204 — pas de body
```

### Lire les logs d'audit (ADMIN)
```javascript
const data = await apiCall(
  '/audit?action=LOGIN_FAILED&success=false&page=0&size=20'
);
```

---

## Exemples d'appels complets — Phase 4

### Créer un devis

```javascript
const data = await apiCall('/devis', {
  method: 'POST',
  body: JSON.stringify({
    projectId:   1,
    clientName:  'Groupe Immobilier SA',
    description: 'Travaux de gros œuvre — Phase 1',
    montantHt:   15000000.00,
    tauxTva:     18.00
  })
});
// HTTP 201 → data.data = DevisResponse
// data.data.devisNumber = "DEV-2026-0001"
// data.data.statut = "BROUILLON"
// data.data.montantTtc = 17700000.00  ← calculé automatiquement
```

### Envoyer un devis au client (BROUILLON → ENVOYE)

```javascript
const data = await apiCall('/devis/1/statut', {
  method: 'PATCH',
  body: JSON.stringify({ statut: 'ENVOYE' })
});
// data.data.statut = "ENVOYE"
```

### Valider un devis (ENVOYE → VALIDE)

```javascript
const data = await apiCall('/devis/1/statut', {
  method: 'PATCH',
  body: JSON.stringify({ statut: 'VALIDE' })
});
```

### Générer une facture depuis un devis validé

```javascript
// POST /factures/from-devis/{devisId} — sans body
const data = await apiCall('/factures/from-devis/1', { method: 'POST' });
// HTTP 201 → data.data = FactureResponse
// data.data.factureNumber = "FAC-2026-0001"
// data.data.statutPaiement = "ATTENTE"
```

### Enregistrer un paiement

```javascript
const data = await apiCall('/factures/1/paiements', {
  method: 'POST',
  body: JSON.stringify({
    montant:      5000000.00,
    datePaiement: '2026-06-10',
    reference:    'VIR-2026-0042'
  })
});
// HTTP 201 → data.data = PaiementResponse
// Le statutPaiement de la facture est mis à jour automatiquement
```

### Télécharger un devis en PDF

```javascript
const response = await fetch(`${API_BASE}/devis/1/export/pdf`, {
  headers: { 'Authorization': `Bearer ${accessToken}` }
});
const blob = await response.blob();
const url = URL.createObjectURL(blob);
const a = document.createElement('a');
a.href = url;
a.download = 'devis-DEV-2026-0001.pdf';
a.click();
```

### Créer une nouvelle version DQE

```javascript
const data = await apiCall('/dqe', {
  method: 'POST',
  body: JSON.stringify({
    projectId: 1,
    notes: 'Révision suite à modification des plans béton'
  })
});
// HTTP 201 → data.data.versionNumber = 2, data.data.isCurrent = true
// L'ancienne version active est désactivée automatiquement
```

### Ajouter une ligne DQE

```javascript
const data = await apiCall('/dqe/4/lignes', {
  method: 'POST',
  body: JSON.stringify({
    reference:       'GO-001',
    description:     'Béton armé fondations',
    quantiteEstimee: 250.000,
    unite:           'M3',
    prixUnitaire:    85000.00,
    ordre:           1
  })
});
// HTTP 201 → data.data.coutTotal = 21250000.00
// Le budgetTotal de la version est recalculé automatiquement
```

### Télécharger la DQE en Excel

```javascript
const response = await fetch(`${API_BASE}/dqe/4/export/excel`, {
  headers: { 'Authorization': `Bearer ${accessToken}` }
});
const blob = await response.blob();
const url = URL.createObjectURL(blob);
const a = document.createElement('a');
a.href = url;
a.download = 'dqe-v4.xlsx';
a.click();
```

### Importer une DQE depuis Excel

```javascript
const formData = new FormData();
formData.append('file', fileInput.files[0]);

const response = await fetch(`${API_BASE}/dqe/import?projectId=1`, {
  method: 'POST',
  headers: { 'Authorization': `Bearer ${accessToken}` },
  // NE PAS mettre Content-Type — le navigateur le set avec le boundary multipart
  body: formData
});
const data = await response.json();
// HTTP 201 → data.data = DQEVersionResponse (nouvelle version)
```

### Récupérer la DQE courante d'un projet

```javascript
const data = await apiCall('/dqe/current?projectId=1');
// data.data.versionNumber, data.data.budgetTotal, data.data.lignes[]
```

---

## Exemples d'appels complets — Phase 5

### Récupérer le planning d'un projet (vue Gantt)

```javascript
const data = await apiCall('/projects/1/planning');
// data.data = [ PlanningPhaseResponse[] triées par ordre ]
// data.data[0].dateDebut, data.data[0].dateFinPrevue, data.data[0].avancement
// data.data[0].enRetard = true si dateFinPrevue < today et avancement < 100
```

### Créer une phase de planning

```javascript
const data = await apiCall('/projects/1/planning', {
  method: 'POST',
  body: JSON.stringify({
    nom:          'Fondations',
    type:         'GROS_OEUVRE',
    dateDebut:    '2026-07-01',
    dateFinPrevue: '2026-09-30',
    responsableId: 3,
    description:  'Coulage des fondations et dallage',
    ordre:        1
  })
});
// HTTP 201 → data.data = PlanningPhaseResponse
```

### Mettre à jour l'avancement d'une phase

```javascript
const data = await apiCall('/planning/1/avancement', {
  method: 'PATCH',
  body: JSON.stringify({ avancement: 75 })
});
// data.data.avancement = 75
// data.data.enRetard recalculé automatiquement
```

### Déclarer un matériau

```javascript
const data = await apiCall('/projects/1/materiaux', {
  method: 'POST',
  body: JSON.stringify({
    reference:        'MAT-BET-001',
    description:      'Béton armé B25',
    quantiteDeclaree: 300.000,
    unite:            'M3',
    seuilAlerte:      50.000
  })
});
// HTTP 201 → data.data.quantiteRestante = 300.000 (= quantiteDeclaree)
// data.data.alerteSeuilBas = false
```

### Enregistrer une utilisation de matériau

```javascript
const data = await apiCall('/materiaux/1/utilisations', {
  method: 'POST',
  body: JSON.stringify({
    quantite:        25.500,
    dateUtilisation: '2026-06-10',
    notes:           'Coulage dalle RDC zone A'
  })
});
// HTTP 201 → data.data = MateriauUtilisationResponse
// La quantiteRestante du matériau est décrémentée automatiquement
// Vérifier alerteSeuilBas via GET /materiaux/1
```

### Lister les matériaux avec alertes

```javascript
const data = await apiCall('/projects/1/materiaux');
const alertes = data.data.filter(m => m.alerteSeuilBas);
// alertes = matériaux dont quantiteRestante <= seuilAlerte
```

### Enregistrer un contrôle de matériau

```javascript
const data = await apiCall('/projects/1/controles', {
  method: 'POST',
  body: JSON.stringify({
    materiauId:   1,
    controleurId: 4,
    typeMateriau: 'Béton armé B25 — Fondations',
    dateControle: '2026-06-15',
    observations: 'Résistance conforme à 28 jours',
    statut:       'CONFORME'
  })
});
// HTTP 201 → data.data = ControleMateriauResponse
```

### Télécharger le rapport de contrôle PDF

```javascript
const response = await fetch(`${API_BASE}/controles/1/export/pdf`, {
  headers: { 'Authorization': `Bearer ${accessToken}` }
});
const blob = await response.blob();
const url = URL.createObjectURL(blob);
const a = document.createElement('a');
a.href = url;
a.download = 'controle-1.pdf';
a.click();
```

---

## Module 9 — Logistique & Livraisons (Phase 6)

### Lister et créer des fournisseurs

```javascript
// Liste paginée avec filtre
const data = await apiCall('/fournisseurs?search=matériaux&activeOnly=true&page=0&size=20');
// data.data.content = [ { id, nom, siret, email, telephone, active, ... } ]

// Créer un fournisseur
const data = await apiCall('/fournisseurs', {
  method: 'POST',
  body: JSON.stringify({
    nom:       'Matériaux du Sud SARL',
    siret:     '12345678901234',
    email:     'contact@mat-sud.fr',
    telephone: '04 91 00 00 00',
    adresse:   '12 rue des Entrepreneurs, 13001 Marseille'
  })
});
// HTTP 201 → data.data = FournisseurResponse
```

### Créer un bon de livraison

```javascript
// POST /api/v1/projects/{projectId}/livraisons
const data = await apiCall('/projects/1/livraisons', {
  method: 'POST',
  body: JSON.stringify({
    fournisseurId:       2,
    dateLivraisonPrevue: '2026-07-10',
    notes:               'Livraison chantier Lot A — ciment et sable'
  })
});
// HTTP 201 → data.data = { id, numero: "BL-2026-0001", statut: "PLANIFIEE", ... }
```

### Ajouter des lignes au bon de livraison

```javascript
// POST /api/v1/livraisons/{id}/lignes
// Uniquement si statut PLANIFIEE
const data = await apiCall('/livraisons/1/lignes', {
  method: 'POST',
  body: JSON.stringify({
    materiauId:        3,        // null si non lié au stock
    referenceMateriau: 'CIM-325',
    description:       'Ciment Portland 325',
    quantite:          10.0,
    unite:             'T',
    quantiteRecue:     0         // mis à jour lors de la réception
  })
});
// HTTP 201 → data.data = LigneBonLivraisonResponse
```

### Réceptionner une livraison (mise à jour automatique du stock)

```javascript
// PATCH /api/v1/livraisons/{id}/statut
// LIVREE ou PARTIELLE → incrémente quantiteRestante des matériaux liés
const data = await apiCall('/livraisons/1/statut', {
  method: 'PATCH',
  body: JSON.stringify({
    statut:              'LIVREE',
    dateLivraisonReelle: '2026-07-10'
  })
});
// HTTP 200 → data.data.statut = "LIVREE"
// → quantiteRestante des matériaux liés augmentée automatiquement

// Workflow statuts autorisés :
// PLANIFIEE → LIVREE      (livraison complète reçue)
// PLANIFIEE → PARTIELLE   (livraison partielle, stock mis à jour)
// PLANIFIEE → ANNULEE     (livraison annulée, pas de mise à jour stock)
```

### Gérer les erreurs workflow livraison

```javascript
// Erreur si tentative de modifier un bon non PLANIFIEE
// HTTP 409 → { "error": { "code": "DELIVERY_WORKFLOW_ERROR", "message": "..." } }
switch (error.code) {
  case 'DELIVERY_NOT_FOUND':     // 404 — bon ou ligne introuvable
  case 'SUPPLIER_NOT_FOUND':     // 404 — fournisseur introuvable
  case 'DELIVERY_WORKFLOW_ERROR': // 409 — transition invalide ou modification interdite
    showError(error.message);
    break;
}
```

---

## 7. Notifications & SSE (Phase 7)

### Abonnement au flux temps réel

```javascript
// Utiliser @microsoft/fetch-event-source pour les headers custom
import { fetchEventSource } from '@microsoft/fetch-event-source';

async function subscribeToNotifications(accessToken, onNotification) {
  await fetchEventSource(`${API_BASE}/notifications/stream`, {
    method: 'GET',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      Accept: 'text/event-stream',
    },
    onmessage(event) {
      const notif = JSON.parse(event.data);
      onNotification(notif);
    },
    onerror(err) {
      console.warn('SSE error, reconnecting...', err);
      // fetchEventSource reconnecte automatiquement
    },
  });
}
```

### Récupérer les notifications non lues (badge)

```javascript
const { data } = await apiCall(`${API_BASE}/notifications/count-unread`);
setBadgeCount(data.unread); // Afficher le compteur dans le header
```

### Marquer comme lue

```javascript
// Une seule notification
await apiCall(`${API_BASE}/notifications/42/lire`, { method: 'PATCH' });

// Toutes les notifications
await apiCall(`${API_BASE}/notifications/lire-tout`, { method: 'PATCH' });
```

---

## 8. Rapports & Exports (Phase 7)

### Télécharger un rapport

Les rapports sont des fichiers binaires — utiliser un lien ou `window.open`.

```javascript
// Téléchargement via un lien HTML
const formats = ['pdf', 'xlsx', 'csv'];

function downloadReport(type, projectId, format, accessToken) {
  // type : 'avancement' | 'materiaux' | 'livraisons' | 'financier'
  const url = `${API_BASE}/rapports/${type}/${projectId}/${format}`;
  fetch(url, {
    headers: { Authorization: `Bearer ${accessToken}` }
  })
    .then(res => res.blob())
    .then(blob => {
      const ext = format; // pdf, xlsx ou csv
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = `rapport_${type}_${projectId}.${ext}`;
      a.click();
      URL.revokeObjectURL(a.href);
    });
}

// Exemples d'appel
downloadReport('avancement', 3, 'pdf', token);    // Rapport PDF phases
downloadReport('materiaux',  3, 'xlsx', token);   // Excel matériaux
downloadReport('financier',  3, 'csv', token);    // CSV devis/factures
```

### Dashboard — KPIs globaux

```javascript
// Accessible aux rôles : ADMIN, DIRECTION, RESPONSABLE_PROJET
const { data: kpis } = await apiCall(`${API_BASE}/dashboard/kpis`);
// kpis.projetsEnCours, kpis.budgetTotalEngage, kpis.facturesImpayees...

const { data: alertes } = await apiCall(`${API_BASE}/dashboard/alertes`);
// alertes.materiauxEnAlerte[], alertes.phasesEnRetard[], alertes.devisEnAttente[]...
```

### Avancement d'un projet

```javascript
const { data } = await apiCall(`${API_BASE}/dashboard/projets/3/avancement`);
// data.avancementGlobal = 72, data.phasesTerminees = 3, data.phasesEnRetard = 1
```

---

## 9. Webhooks (Phase 8 — ADMIN uniquement)

Les webhooks notifient un endpoint externe à chaque événement métier via HTTP POST signé HMAC-SHA256.

### Créer un webhook

```javascript
const data = await apiCall('/webhooks', {
  method: 'POST',
  body: JSON.stringify({
    name:   'ERP Intégration',
    url:    'https://erp.menko.com/hooks/building',
    events: ['project.created', 'devis.validated', 'livraison.received'],
    secret: 'mon-secret-32-chars-minimum-ici'
  })
});
// HTTP 201 → data.data = { id, name, url, events, active: true, createdAt }
// Le secret n'est jamais retourné après la création
```

### Activer / désactiver un webhook

```javascript
// Désactiver
await apiCall('/webhooks/1/toggle?active=false', { method: 'PUT' });
// Réactiver
await apiCall('/webhooks/1/toggle?active=true', { method: 'PUT' });
```

### Consulter l'historique des livraisons

```javascript
const data = await apiCall('/webhooks/1/deliveries?page=0&size=20');
// data.data.content[].success      → true si HTTP 2xx reçu
// data.data.content[].responseStatus → code HTTP retourné par le destinataire
// data.data.content[].attemptCount  → nombre de tentatives (max 3)
// data.data.content[].eventType     → "project.created", "devis.validated", etc.
```

### Vérifier la signature côté récepteur (Node.js)

```javascript
const crypto = require('crypto');

// Dans votre handler webhook destinataire
app.post('/hooks/building', (req, res) => {
  const signature = req.headers['x-menko-signature'];
  const body = JSON.stringify(req.body);
  const expected = 'sha256=' + crypto
    .createHmac('sha256', process.env.WEBHOOK_SECRET)
    .update(body)
    .digest('hex');

  if (!crypto.timingSafeEqual(Buffer.from(signature), Buffer.from(expected))) {
    return res.status(401).send('Invalid signature');
  }

  const { event, payload, timestamp } = req.body;
  // event = "project.created"
  // payload = { id: 42, name: "Chantier Lot A", ... }
  res.status(200).send('OK');
});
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

---

## Variables d'environnement recommandées

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_APP_NAME=Menko Building
```

---

## Documents de référence

| Document | Contenu |
|---|---|
| [`FRONTEND_CONTRACT.md`](../../FRONTEND_CONTRACT.md) | Tous les endpoints, schémas JSON, codes d'erreur |
| [`auth-guide.md`](auth-guide.md) | Flux auth détaillé, intercepteur refresh |
| [`rbac-matrix.md`](rbac-matrix.md) | Matrice rôles/permissions |
| [`error-codes.md`](error-codes.md) | Tous les codes d'erreur |
| [`pagination-guide.md`](pagination-guide.md) | Format pagination, exemples |
| [`websocket-events.md`](websocket-events.md) | Événements SSE temps réel, types, fréquence |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
