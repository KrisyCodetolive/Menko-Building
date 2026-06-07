# Matrice RBAC — Rôles & Permissions

## Rôles disponibles

| Rôle | Description | Portée |
|---|---|---|
| `ADMIN` | Accès total — création comptes, paramétrage | Global |
| `RESPONSABLE_PROJET` | Création/gestion projets, validation documents | Global |
| `CHEF_CHANTIER` | Suivi quotidien, matériaux, avancement | Par projet affecté |
| `RESPONSABLE_LOGISTIQUE` | Livraisons, stocks, bons de livraison | Par projet affecté |
| `DIRECTION` | Lecture rapports, tableau de bord global | Global (lecture seule) |

---

## Matrice des permissions par rôle

| Permission | ADMIN | RESP_PROJET | CHEF_CHANTIER | RESP_LOGISTIQUE | DIRECTION |
|---|:---:|:---:|:---:|:---:|:---:|
| **Gestion utilisateurs** |  |  |  |  |  |
| `USER_MANAGE` | ✅ | ❌ | ❌ | ❌ | ❌ |
| **Projets** |  |  |  |  |  |
| `PROJECT_READ` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `PROJECT_WRITE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| `PROJECT_DELETE` | ✅ | ❌ | ❌ | ❌ | ❌ |
| **Documents** |  |  |  |  |  |
| `DOCUMENT_READ` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `DOCUMENT_UPLOAD` | ✅ | ✅ | ✅ | ❌ | ❌ |
| `DOCUMENT_DELETE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| **Devis & Facturation** |  |  |  |  |  |
| `DEVIS_WRITE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| `DEVIS_VALIDATE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| `FACTURE_GENERATE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| **DQE** |  |  |  |  |  |
| `DQE_READ` | ✅ | ✅ | ✅ | ❌ | ✅ |
| `DQE_WRITE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| **Planning** |  |  |  |  |  |
| `PLANNING_READ` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `PLANNING_WRITE` | ✅ | ✅ | ✅ | ❌ | ❌ |
| **Matériaux** |  |  |  |  |  |
| `MATERIAL_READ` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `MATERIAL_WRITE` | ✅ | ✅ | ✅ | ❌ | ❌ |
| `MATERIAL_CONTROL_WRITE` | ✅ | ✅ | ✅ | ❌ | ❌ |
| **Logistique** |  |  |  |  |  |
| `DELIVERY_READ` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `DELIVERY_WRITE` | ✅ | ✅ | ❌ | ✅ | ❌ |
| **Intervenants** |  |  |  |  |  |
| `INTERVENANT_READ` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `INTERVENANT_WRITE` | ✅ | ✅ | ❌ | ❌ | ❌ |
| **Rapports** |  |  |  |  |  |
| `REPORT_EXPORT_PDF` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `REPORT_EXPORT_EXCEL` | ✅ | ✅ | ❌ | ❌ | ✅ |
| **Audit** |  |  |  |  |  |
| `AUDIT_LOG_READ` | ✅ | ❌ | ❌ | ❌ | ❌ |
| **Webhooks** |  |  |  |  |  |
| Gestion webhooks | ✅ (rôle) | ❌ | ❌ | ❌ | ❌ |

---

## Comment vérifier les permissions côté frontend

### Option 1 — Décoder le JWT
```javascript
function decodeJwt(token) {
  const payload = token.split('.')[1];
  return JSON.parse(atob(payload));
}

const decoded = decodeJwt(accessToken);
const permissions = decoded.authorities;  // ["MATERIAL_READ", "PLANNING_READ", ...]
const role = decoded.role;                // "CHEF_CHANTIER"

function hasPermission(perm) {
  return permissions.includes(perm);
}

function hasRole(r) {
  return role === r;
}
```

### Option 2 — Stocker lors du login
```javascript
// Au login, stocker les infos dans le state global
const { user } = loginResponse.data;
// user.role = "CHEF_CHANTIER"
// Les permissions détaillées sont dans le JWT
```

---

## Isolation par projet

Les rôles `CHEF_CHANTIER` et `RESPONSABLE_LOGISTIQUE` ont une contrainte supplémentaire :
- Ils ne peuvent accéder qu'aux projets **auxquels ils sont affectés**
- Le backend vérifie l'affectation à chaque requête par `projectId`
- Si l'utilisateur n'est pas affecté → `403 ACCESS_DENIED`

**Implication frontend :** ne pas afficher de lien vers un projet si l'utilisateur n'y est pas affecté (même si la permission `PROJECT_READ` est présente).

---

## Endpoints Phase 1 par permission requise

| Endpoint | Permission / Condition |
|---|---|
| `POST /api/v1/auth/login` | Public |
| `POST /api/v1/auth/refresh` | Public |
| `POST /api/v1/auth/logout` | Bearer requis |
| `POST /api/v1/auth/forgot-password` | Public |
| `POST /api/v1/auth/reset-password` | Public |
| `GET /api/v1/users/me` | Tout utilisateur authentifié |
| `GET /api/v1/users` | `USER_MANAGE` |
| `GET /api/v1/users/{id}` | `USER_MANAGE` |
| `POST /api/v1/users` | `USER_MANAGE` |
| `PUT /api/v1/users/{id}` | `USER_MANAGE` |
| `DELETE /api/v1/users/{id}` | `USER_MANAGE` |
| `POST /api/v1/users/{id}/unlock` | `USER_MANAGE` |
| `GET /api/v1/users/{id}/login-history` | `USER_MANAGE` |
| `GET /api/v1/audit/logs` | `AUDIT_LOG_READ` |
| `GET /api/v1/audit/users/{userId}/login-history` | `AUDIT_LOG_READ` |
| `* /api/v1/webhooks/**` | `ROLE_ADMIN` (rôle direct, pas une permission) |
