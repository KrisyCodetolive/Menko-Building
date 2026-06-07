# SSE — Événements temps réel

Menko Building utilise **Server-Sent Events (SSE)** pour les notifications temps réel.  
Il n'y a pas de WebSocket — SSE est unidirectionnel (serveur → client), suffisant pour les alertes.

---

## Connexion

```
GET /api/v1/notifications/stream
Authorization: Bearer <accessToken>
Accept: text/event-stream
```

La connexion reste ouverte. Le navigateur gère la reconnexion automatique si elle est coupée.

### Code frontend recommandé

```javascript
function connectSSE(accessToken) {
  // EventSource ne supporte pas nativement les headers custom
  // Utiliser une lib comme @microsoft/fetch-event-source ou un proxy
  const es = new EventSource(
    `${API_BASE}/notifications/stream?token=${accessToken}`
    // OU utiliser fetch-event-source avec Authorization header
  );

  es.onmessage = (event) => {
    const notif = JSON.parse(event.data);
    handleNotification(notif);
  };

  es.onerror = (err) => {
    // Le navigateur reconnecte automatiquement après un délai
    console.warn('SSE déconnecté, reconnexion en cours...', err);
  };

  return es; // Conserver la référence pour es.close()
}
```

> **Note :** `EventSource` natif ne permet pas d'envoyer un header `Authorization`.  
> Solutions recommandées :
> - **`@microsoft/fetch-event-source`** (npm) — supporte les headers custom
> - Passer le token en query param `?token=...` si configuré côté serveur
> - Utiliser un cookie `httpOnly` pour l'authentification SSE

---

## Structure d'un événement

Tous les événements SSE ont le format :

```
data: <JSON>\n\n
```

Le JSON correspond à l'objet `Notification` complet :

```json
{
  "id": 42,
  "userId": 7,
  "projectId": 3,
  "type": "PHASE_RETARD",
  "titre": "Phase en retard",
  "message": "La phase GROS_OEUVRE du projet P-2025-0003 est en retard (avancement : 65%).",
  "lue": false,
  "createdAt": "2025-01-15T08:00:00Z"
}
```

---

## Types d'événements

### `PHASE_RETARD`
- **Déclencheur :** Scheduler quotidien 8h00 — phase dont la date de fin prévue est dépassée et avancement < 100 %
- **`projectId` :** présent (projet concerné)
- **Exemple de message :** `"La phase SECOND_OEUVRE du projet P-2025-0003 est en retard (avancement : 40%)."`

### `MATERIAU_SEUIL_BAS`
- **Déclencheur :** Scheduler quotidien 8h00 — matériau dont `quantiteRestante <= seuilAlerte`
- **`projectId` :** présent (projet concerné)
- **Exemple de message :** `"Le matériau BET-C25 (Béton C25/30) est en rupture imminente : 2.5 m3 restants (seuil : 5.0 m3)."`

### `DEVIS_EN_ATTENTE`
- **Déclencheur :** Scheduler quotidien 8h00 — devis au statut `ENVOYE` depuis plus de 7 jours
- **`projectId` :** null (pas de lien projet direct)
- **Exemple de message :** `"Le devis DEV-2025-0022 (48 000,00 €) est en attente de validation depuis 8 jours."`

### `LIVRAISON_PLANIFIEE`
- **Déclencheur :** Scheduler quotidien 8h00 — bon de livraison en statut `PLANIFIEE`
- **`projectId` :** présent (projet concerné)
- **Exemple de message :** `"Livraison planifiée BL-2025-0008 (Lafarge Matériaux) — date prévue : 16/01/2025."`

### `SYSTEME`
- **Déclencheur :** Notifications manuelles ou événements système
- **`projectId` :** optionnel

---

## Cycle de vie de la connexion

```
Client                              Serveur
  |                                   |
  |── GET /notifications/stream ──▶   |
  |                                   |
  |◀── data: {"type":"PHASE_RETARD"...|  (event poussé lors du scheduler 8h)
  |                                   |
  |◀── data: {"type":"MATERIAU_SEUIL..|  (même flush)
  |                                   |
  |     [connexion maintenue ouverte] |
  |                                   |
  |── close() ──────────────────────▶ |  (logout ou démontage composant)
```

---

## Gestion recommandée côté frontend

```javascript
let eventSource = null;

function startNotifications(accessToken, onNotification) {
  if (eventSource) eventSource.close();
  eventSource = connectSSE(accessToken);
  eventSource.onmessage = (e) => onNotification(JSON.parse(e.data));
}

function stopNotifications() {
  if (eventSource) {
    eventSource.close();
    eventSource = null;
  }
}

// Appeler startNotifications() après login
// Appeler stopNotifications() après logout
```

---

## Fréquence d'envoi

Les alertes automatiques sont générées **une fois par jour à 8h00** (heure serveur).  
Un utilisateur connecté à ce moment recevra les événements en temps réel.  
Un utilisateur connecté après 8h retrouvera ses notifications via `GET /api/v1/notifications`.
