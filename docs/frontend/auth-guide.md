# Guide d'Authentification — Menko Building API

## Vue d'ensemble

L'API utilise **JWT (JSON Web Token)** avec deux tokens :

| Token | Durée de vie | Stockage recommandé | Utilisation |
|---|---|---|---|
| `accessToken` | 15 minutes | Mémoire (variable JS) | `Authorization: Bearer` header |
| `refreshToken` | 7 jours | `httpOnly` cookie ou `localStorage` sécurisé | Renouvellement du access token |

---

## 1. Connexion

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "user@menko-building.com",
  "password": "MonPass@123"
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "accessToken":    "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken":   "a3f7b1c2d4e5f6...",
    "expiresInSeconds": 900,
    "user": {
      "id":        1,
      "email":     "user@menko-building.com",
      "firstName": "Jean",
      "lastName":  "Dupont",
      "role":      "CHEF_CHANTIER"
    }
  }
}
```

**À faire après connexion :**
1. Stocker `accessToken` en mémoire (variable module ou state React/Vue)
2. Stocker `refreshToken` de manière sécurisée
3. Calculer l'heure d'expiration : `Date.now() + (data.expiresInSeconds * 1000)`

---

## 2. Utiliser l'access token

Toutes les requêtes authentifiées doivent inclure le header :

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**Exemple :**
```javascript
const response = await fetch(`${API_BASE}/api/v1/users/me`, {
  headers: {
    'Authorization': `Bearer ${accessToken}`,
    'Content-Type': 'application/json'
  }
});
```

---

## 3. Renouvellement automatique (refresh)

Quand le serveur retourne `401 UNAUTHORIZED` avec `error.code = "UNAUTHORIZED"` (access token expiré) :

```http
POST /api/v1/auth/refresh
Content-Type: application/json

{
  "refreshToken": "a3f7b1c2d4e5f6..."
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "data": {
    "accessToken":    "eyJhbGciOiJIUzI1NiJ9...NOUVEAU",
    "refreshToken":   "b4g8c2d3e6f7...NOUVEAU",
    "expiresInSeconds": 900
  }
}
```

> **IMPORTANT — Rotation :** l'ancien `refreshToken` est invalidé. Toujours stocker le **nouveau** `refreshToken` retourné.

**Intercepteur recommandé :**
```javascript
let isRefreshing = false;
let refreshQueue = [];

async function apiCall(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: {
      ...options.headers,
      'Authorization': `Bearer ${getAccessToken()}`
    }
  });

  if (response.status === 401) {
    const data = await response.json();
    if (data.error?.code === 'UNAUTHORIZED') {
      return await handleTokenRefresh(url, options);
    }
    redirectToLogin();
  }

  return response.json();
}

async function handleTokenRefresh(originalUrl, originalOptions) {
  if (isRefreshing) {
    // Mettre en file d'attente les requêtes pendant le refresh
    return new Promise((resolve) => {
      refreshQueue.push(() => resolve(apiCall(originalUrl, originalOptions)));
    });
  }

  isRefreshing = true;
  try {
    const res = await fetch('/api/v1/auth/refresh', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: getRefreshToken() })
    });
    const data = await res.json();

    if (!data.success) {
      redirectToLogin();
      return;
    }

    setAccessToken(data.data.accessToken);
    setRefreshToken(data.data.refreshToken);   // ROTATION — toujours stocker le nouveau

    // Rejouer les requêtes en attente
    refreshQueue.forEach(fn => fn());
    refreshQueue = [];

    return apiCall(originalUrl, originalOptions);
  } finally {
    isRefreshing = false;
  }
}
```

---

## 4. Déconnexion

```http
POST /api/v1/auth/logout
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "refreshToken": "a3f7b1c2d4e5f6..."
}
```

**Réponse 200 :**
```json
{
  "success": true,
  "message": "Déconnexion réussie"
}
```

**À faire côté frontend :**
1. Appeler l'endpoint logout (révoque le refresh token côté serveur)
2. Supprimer `accessToken` de la mémoire
3. Supprimer `refreshToken` du stockage
4. Rediriger vers la page de connexion

---

## 5. Réinitialisation du mot de passe

### Étape 1 — Demande de réinitialisation

```http
POST /api/v1/auth/forgot-password
Content-Type: application/json

{
  "email": "user@menko-building.com"
}
```

> Toujours 200 — ne révèle pas si l'email existe (sécurité).

### Étape 2 — Réinitialisation avec le token reçu par email

```http
POST /api/v1/auth/reset-password
Content-Type: application/json

{
  "token":       "uuid-reçu-dans-le-lien-email",
  "newPassword": "NouveauPass@123"
}
```

**Token valide 1 heure.**

---

## 6. Gestion des cas d'erreur d'authentification

| Scénario | HTTP | error.code | Action frontend |
|---|---|---|---|
| Mauvais mot de passe | 401 | `INVALID_CREDENTIALS` | Afficher message générique |
| Compte désactivé | 401 | `ACCOUNT_DISABLED` | Message "Compte désactivé — contacter admin" |
| Compte verrouillé | 401 | `ACCOUNT_LOCKED` | Message "Trop de tentatives — réessayer dans 30 min" |
| Access token expiré | 401 | `UNAUTHORIZED` | Appeler refresh automatiquement |
| Refresh token invalide | 401 | `INVALID_REFRESH_TOKEN` | Rediriger vers login |
| Token reset expiré | 400 | `INVALID_RESET_TOKEN` | Proposer de re-demander un lien |
| Trop de tentatives | 429 | `RATE_LIMIT_EXCEEDED` | Message "Trop de tentatives — réessayer dans quelques minutes" |

---

## 7. Structure du JWT (access token décodé)

```json
{
  "sub": "1",
  "email": "user@menko-building.com",
  "role": "CHEF_CHANTIER",
  "authorities": ["MATERIAL_READ", "MATERIAL_WRITE", "PLANNING_READ", ...],
  "iat": 1705312200,
  "exp": 1705313100
}
```

> Le frontend peut décoder le JWT (base64) pour lire le rôle et les permissions **sans appel réseau**, mais doit toujours se fier à la réponse serveur en cas de conflit.
