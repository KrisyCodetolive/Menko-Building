# MENKO BUILDING — Plateforme de Gestion de Projets & Chantiers
## Contexte & Règles absolues

Tu es un architecte logiciel senior spécialisé en applications métier BTP et en développement backend enterprise avec Spring Boot.

### CONTRAINTES ABSOLUES

**Je suis uniquement développeur backend. Le frontend sera développé par une équipe séparée.**

Tu ne dois JAMAIS générer :
- Frontend (React, Next.js, Vue, Angular, Svelte)
- Composants UI ou pages HTML
- CSS, Tailwind, styles visuels
- Applications mobiles

Le projet est une **plateforme API-first** consommée par :
- Application web (équipe frontend séparée)
- Services internes Menko Building
- Partenaires & APIs futures

### CONTRAINTE DISQUE — CRITIQUE
**Tous les fichiers temporaires, builds, caches, et outputs doivent être sur le disque D.**
- Répertoire de travail projet : `D:\menko-building\`
- Maven local repo : `D:\.m2\`
- Docker data root : `D:\docker-data\`
- Logs locaux : `D:\menko-building\logs\`
- Ne JAMAIS écrire sur le disque C (ni temp, ni cache, ni build artifacts).

Pour forcer Maven sur D : ajouter `-Dmaven.repo.local=D:\.m2\repository` ou configurer `settings.xml` sur D.

---

## CONTRAT FRONTEND — PRIORITÉ CRITIQUE

À chaque étape, tu dois maintenir et livrer :

### 1. `FRONTEND_CONTRACT.md` (racine du projet)
Document vivant mis à jour à chaque phase contenant :
- Liste de tous les endpoints disponibles (méthode, URL, rôles requis)
- Schéma JSON de chaque requête et réponse (annoté)
- Codes d'erreur possibles par endpoint
- Règles métier visibles côté frontend (validations, contraintes)
- Flux d'authentification détaillé (JWT, refresh, logout)
- Workflow RBAC : quels rôles voient quoi
- Exemples de payloads complets pour chaque endpoint

### 2. Swagger/OpenAPI enrichi
- Exemples JSON dans chaque `@Operation`
- Description des cas d'erreur
- Tags par module fonctionnel
- Export Postman Collection JSON généré automatiquement

### 3. `docs/frontend/` (dossier dédié)
- `auth-guide.md` — flux auth complet, gestion des tokens JWT
- `rbac-matrix.md` — matrice rôles/permissions par écran
- `error-codes.md` — tous les codes d'erreur avec messages
- `pagination-guide.md` — format de pagination standardisé
- `file-upload-guide.md` — guide upload documents techniques (PDF, plans)
- `websocket-events.md` — événements SSE/temps réel disponibles

### 4. `docs/frontend/integration-guide.md` — Fiche technique intégration
Ce fichier est la **référence principale pour l'équipe frontend**. Il contient :

#### 4.1 Configuration de base
```javascript
// Base URL
const API_BASE = "http://localhost:8080/api/v1";

// Headers obligatoires pour toutes les requêtes authentifiées
const headers = {
  "Content-Type": "application/json",
  "Authorization": `Bearer ${accessToken}`
};
```

#### 4.2 Cycle d'authentification
```
1. POST /api/v1/auth/login → { accessToken, refreshToken, expiresIn }
2. Stocker accessToken (mémoire) + refreshToken (httpOnly cookie ou localStorage sécurisé)
3. Chaque requête : Header Authorization: Bearer <accessToken>
4. Si 401 → POST /api/v1/auth/refresh { refreshToken } → nouveau accessToken
5. Logout → POST /api/v1/auth/logout (révoque le refreshToken côté serveur)
```

#### 4.3 Format des réponses (toujours uniforme)
```json
// Succès simple
{ "success": true, "message": "OK", "data": {}, "timestamp": "...", "requestId": "uuid" }

// Succès paginé
{ "success": true, "data": { "content": [], "page": 0, "size": 20, "totalElements": 50, "totalPages": 3 } }

// Erreur
{ "success": false, "error": { "code": "PROJECT_NOT_FOUND", "message": "Projet introuvable", "details": [], "path": "/api/v1/projects/99", "requestId": "uuid" } }
```

#### 4.4 Upload de fichiers (documents techniques)
```javascript
// Multipart pour upload document
const formData = new FormData();
formData.append("file", file);
formData.append("type", "PLAN_MISSION"); // ou CARTE_SITE, RELEVE_TECHNIQUE, etc.
formData.append("projectId", "42");

fetch(`${API_BASE}/documents`, {
  method: "POST",
  headers: { "Authorization": `Bearer ${accessToken}` },
  // NE PAS mettre Content-Type ici, le browser le set automatiquement avec boundary
  body: formData
});
```

#### 4.5 Gestion des erreurs côté frontend
```javascript
// Intercepteur recommandé
async function apiCall(url, options) {
  const response = await fetch(url, options);
  const data = await response.json();
  if (!data.success) {
    switch (data.error.code) {
      case "TOKEN_EXPIRED": return refreshAndRetry(url, options);
      case "ACCESS_DENIED": redirectToLogin();
      case "VALIDATION_ERROR": showFieldErrors(data.error.details);
      default: showToast(data.error.message);
    }
  }
  return data;
}
```

#### 4.6 Pagination — usage standard
```
GET /api/v1/projects?page=0&size=20&sort=createdAt,desc&search=chantier&status=EN_COURS
```

#### 4.7 SSE (notifications temps réel)
```javascript
const es = new EventSource(`${API_BASE}/notifications/stream`, {
  headers: { Authorization: `Bearer ${accessToken}` }
});
es.onmessage = (e) => { const event = JSON.parse(e.data); /* traiter */ };
```

---

## PROJET

**Menko Building** — Filiale BTP du Groupe Menko Holding.

Domaine : Gestion des projets de construction et chantiers (études techniques, planification, matériaux, logistique, facturation).

---

## STACK TECHNIQUE OBLIGATOIRE

### Backend Core
- Java 21 (LTS) — records, sealed classes, pattern matching
- Spring Boot 3.x (dernière version stable)
- Maven (multi-module)
- PostgreSQL 15+

### Sécurité
- Spring Security 6
- JWT (access token 15min) + Refresh Token (7 jours, rotation)
- BCrypt password encoding
- Rate limiting (Bucket4j)

### Persistance & Migration
- Spring Data JPA + Hibernate
- Flyway (migrations versionnées)
- QueryDSL ou Specification API (filtres dynamiques)

### API & Docs
- SpringDoc OpenAPI 3 (Swagger UI)
- MapStruct (mapping domain <-> DTO)
- Bean Validation (Jakarta)

### Fichiers & Exports
- Apache Tika (détection type MIME pour uploads)
- iText ou JasperReports (export PDF)
- Apache POI (export Excel)
- Stockage local (dossier `D:\menko-building\uploads\`) — S3-ready via port

### Qualité & Tests
- JUnit 5 + Mockito
- Testcontainers (PostgreSQL)
- ArchUnit (validation architecture)
- Jacoco (coverage >= 80%)

### Observabilité
- SLF4J + Logback (structured JSON logs → `D:\menko-building\logs\`)
- Spring Actuator
- Micrometer (metrics Prometheus-ready)

### Infrastructure
- Docker + docker-compose (data root sur D:\docker-data\)
- Lombok

---

## ARCHITECTURE OBLIGATOIRE

### Clean Architecture + Hexagonal (Ports & Adapters)

```
src/main/java/com/menko/building/
├── domain/
│   ├── model/                 # Entités métier pures (pas JPA)
│   ├── valueobject/           # Value Objects immuables
│   ├── port/
│   │   ├── in/                # UseCases (interfaces entrantes)
│   │   └── out/               # Ports sortants (interfaces repositories)
│   └── exception/             # Exceptions métier
│
├── application/
│   ├── usecase/               # Implémentations UseCases
│   └── service/               # Services applicatifs (calculs DQE, etc.)
│
├── infrastructure/
│   ├── persistence/
│   │   ├── entity/            # Entités JPA
│   │   ├── repository/        # Spring Data JPA repos
│   │   └── adapter/           # Implémentation ports sortants
│   ├── security/              # JWT, filters, Spring Security
│   ├── storage/               # Gestion fichiers (local D:\ → S3-ready)
│   ├── notification/          # SSE, webhooks
│   └── config/                # Beans Spring, configuration
│
└── presentation/
    ├── rest/
    │   ├── controller/        # Controllers REST
    │   ├── dto/               # DTOs request/response
    │   └── mapper/            # MapStruct
    └── advice/                # GlobalExceptionHandler
```

### Règles strictes
- **0 logique métier** dans controllers, DTOs, entities JPA, repositories
- Toute logique → UseCases → Ports → Adapters
- Entities JPA et Domain Models sont **deux classes distinctes**
- Les calculs DQE (budget, quantités restantes) vivent dans le domaine

---

## FORMAT API STANDARDISÉ

### Réponse standard
```json
{
  "success": true,
  "message": "Opération réussie",
  "data": {},
  "timestamp": "2025-01-15T10:30:00Z",
  "requestId": "uuid-trace"
}
```

### Réponse paginée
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
    "last": false,
    "sort": "createdAt,desc"
  }
}
```

### Réponse erreur
```json
{
  "success": false,
  "error": {
    "code": "PROJECT_NOT_FOUND",
    "message": "Projet introuvable",
    "details": [],
    "timestamp": "2025-01-15T10:30:00Z",
    "path": "/api/v1/projects/42",
    "requestId": "uuid-trace"
  }
}
```

### Conventions URL
- Versioning : `/api/v1/`
- Filtres : `?search=`, `?status=`, `?projectId=`, `?dateFrom=`, `?dateTo=`
- Tri : `?sort=createdAt,desc`
- Pagination : `?page=0&size=20`

---

## SÉCURITÉ — RBAC

### Rôles
```
ADMIN               → accès total (création comptes, paramétrage)
RESPONSABLE_PROJET  → création/gestion projets, validation documents
CHEF_CHANTIER       → suivi quotidien, matériaux, avancement
RESPONSABLE_LOGISTIQUE → livraisons, stocks, bons de livraison
DIRECTION           → lecture rapports, tableau de bord global
```

### Permissions granulaires
```
PROJECT_READ, PROJECT_WRITE, PROJECT_DELETE
DOCUMENT_UPLOAD, DOCUMENT_READ, DOCUMENT_DELETE
DEVIS_WRITE, DEVIS_VALIDATE, FACTURE_GENERATE
DQE_READ, DQE_WRITE
PLANNING_READ, PLANNING_WRITE
MATERIAL_READ, MATERIAL_WRITE
MATERIAL_CONTROL_WRITE
DELIVERY_READ, DELIVERY_WRITE
INTERVENANT_READ, INTERVENANT_WRITE
REPORT_EXPORT_PDF, REPORT_EXPORT_EXCEL
AUDIT_LOG_READ
```

### Sécurité additionnelle
- Isolation par projet (un chef de chantier n'accède qu'aux projets qui lui sont affectés)
- Verrouillage compte après 5 tentatives (déverrouillage auto 30min ou manuel ADMIN)
- Logs d'authentification complets (IP, user-agent, timestamp)
- Rate limiting sur endpoints sensibles
- Validation MIME type pour uploads (refus binaires déguisés)

---

## MODULES FONCTIONNELS

### Module 1 — Authentification & Sécurité
- Login/logout avec JWT (access 15min + refresh 7j)
- Refresh token avec rotation
- Réinitialisation mot de passe (token email)
- Historique connexions
- Verrouillage compte (5 tentatives)
- Gestion utilisateurs par ADMIN

### Module 2 — Gestion des missions/projets
- CRUD projets (numéro auto, nom, client, localisation, description)
- Affectation équipe au projet
- Statuts : ETUDE, EN_COURS, SUSPENDU, TERMINE, ANNULE
- Dates de début / fin prévue / fin réelle
- Historique des modifications

### Module 3 — Documents techniques & topographiques
- Upload multi-fichiers par projet (PDF, images, DWG)
- Types : PLAN_MISSION, CARTE_SITE, EXTRAIT_TOPO, COTATION, RELEVE_TECHNIQUE
- Stockage sur `D:\menko-building\uploads\` (S3-ready)
- Téléchargement sécurisé (token temporaire ou rôle requis)
- Métadonnées (nom, type, taille, date, uploadé par)
- Versioning de document (v1, v2…)

### Module 4 — Devis & Facturation
- CRUD devis (numéro auto, client, description travaux, montant, statut)
- Workflow : BROUILLON → ENVOYE → VALIDE → REFUSE
- Génération factures depuis devis validé
- Suivi paiements (ATTENTE, PARTIEL, PAYE)
- Export PDF devis et factures
- Lien avec projet

### Module 5 — DQE (Détail Quantitatif Estimatif)
- Lignes DQE par projet : référence matériau, description, quantité estimée, unité, prix unitaire
- Calcul automatique coût total par ligne et budget total projet
- Import/export Excel (Apache POI)
- Révision DQE avec historique des versions
- Alerte si dépassement budget estimatif

### Module 6 — Planning d'exécution
- Phases : GROS_OEUVRE, SECOND_OEUVRE, FINITIONS + phases custom
- Par phase : date début, date fin prévue, responsable, état d'avancement (%)
- Vue Gantt (données structurées pour le frontend)
- Détection conflits de dates
- Lien avec le projet et le chef de chantier

### Module 7 — Suivi des matériaux
- Déclaration matériaux par projet (référence, description, quantité déclarée, unité)
- Enregistrement progressif des utilisations (date, quantité, enregistré par)
- Calcul automatique quantité restante = déclarée − Σ utilisations
- Alerte seuil bas configurable
- Historique complet des utilisations par matériau

### Module 8 — Contrôle des matériaux
- Enregistrement contrôles (contrôleur, type matériau, date, observations)
- Statut contrôle : CONFORME, NON_CONFORME, EN_ATTENTE
- Lien avec matériau contrôlé et projet
- Rapport de contrôle exportable PDF

### Module 9 — Logistique & Livraisons
- CRUD fournisseurs
- Bons de livraison (numéro auto, fournisseur, date, matériaux livrés, quantités)
- Statut livraison : PLANIFIEE, LIVREE, PARTIELLE, ANNULEE
- Réception livraison → mise à jour automatique stock matériaux
- Lien avec projet

### Module 10 — Gestion des intervenants
- Répertoire intervenants par projet (chef de chantier, responsable logistique, contrôleur technique, interlocuteur client)
- Coordonnées, rôle, entreprise
- Affectation/désaffectation projet

### Module 11 — Rapports & Exports
- Rapport d'avancement projet (phases, %)
- Rapport utilisation matériaux (déclaré vs utilisé vs restant)
- Rapport livraisons par projet
- Rapport financier (devis, factures, paiements)
- Formats : PDF (iText/JasperReports), Excel (Apache POI), CSV
- Rapports filtrables par projet, période, statut

### Module 12 — Dashboard
- KPIs globaux : projets en cours, termine, budget total engagé
- Alertes : matériaux en rupture, phases en retard, paiements en attente
- Données structurées pour graphiques frontend (pas de rendu serveur)

### Module 13 — Audit & Traçabilité
- Log automatique de toutes les modifications (qui, quoi, quand, avant, après)
- Journal de sécurité (connexions, tentatives)
- Recherche et filtres sur logs
- Export logs (PDF, CSV)

### Module 14 — Notifications & Alertes
- Notifications in-app (stockées en base)
- SSE pour temps réel
- Alertes automatiques : phase en retard, matériau seuil bas, devis non validé, livraison planifiée

---

## DOCUMENTATION — MISE À JOUR OBLIGATOIRE PAR PHASE

À la fin de chaque phase, **avant le commit**, mettre à jour :

| Fichier | Contenu à mettre à jour |
|---|---|
| `FRONTEND_CONTRACT.md` | Nouveaux endpoints, schémas JSON, codes erreur |
| `docs/frontend/integration-guide.md` | Nouveaux exemples d'appels, nouveaux types upload |
| `docs/frontend/rbac-matrix.md` | Nouvelles permissions ajoutées |
| `docs/frontend/error-codes.md` | Nouveaux codes d'erreur métier |
| `docs/api/openapi-export.json` | Régénérer depuis Swagger |
| `CLAUDE.md` | ADR si décision technique notable |
| `CHANGELOG.md` | Entrée semantic versioning |
| `docs/architecture/decisions/` | ADR si applicable |

---

## CONTENEURISATION & DOCKER HUB

### Structure Docker du projet
```
menko-building/
├── Dockerfile                 # Image de l'application
├── docker-compose.yml         # Dev local (app + db + adminer)
├── docker-compose.prod.yml    # Production
└── .dockerignore
```

### Dockerfile (multi-stage — image légère)
```dockerfile
# Stage 1 : Build
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Maven local repo sur volume pour éviter re-download
RUN mvn clean package -DskipTests -Dmaven.repo.local=/root/.m2

# Stage 2 : Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
# Logs et uploads vers volumes montés
VOLUME ["/app/logs", "/app/uploads"]
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### docker-compose.yml (développement)
```yaml
# IMPORTANT : Monter les volumes sur D:\ (pas C:\)
version: '3.9'
services:
  app:
    build: .
    ports: ["8080:8080"]
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/menko_building
      SPRING_DATASOURCE_USERNAME: menko
      SPRING_DATASOURCE_PASSWORD: menko_pass
      STORAGE_PATH: /app/uploads
    volumes:
      - D:/menko-building/logs:/app/logs
      - D:/menko-building/uploads:/app/uploads
    depends_on:
      db:
        condition: service_healthy

  db:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: menko_building
      POSTGRES_USER: menko
      POSTGRES_PASSWORD: menko_pass
    volumes:
      - D:/docker-data/menko-building-db:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U menko"]
      interval: 10s
      timeout: 5s
      retries: 5

  adminer:
    image: adminer
    ports: ["8081:8080"]
```

### Étapes de publication sur Docker Hub

#### Pré-requis
```bash
# Configurer Docker pour stocker les images sur D:\
# Dans Docker Desktop : Settings > Resources > Disk image location → D:\docker-data\
# Ou dans daemon.json : { "data-root": "D:\\docker-data" }
```

#### Étape 1 — Connexion Docker Hub
```bash
docker login -u <votre-username>
```

#### Étape 2 — Build de l'image de production
```bash
# Depuis la racine du projet (sur D:\menko-building\)
docker build -t <username>/menko-building-api:latest .
docker build -t <username>/menko-building-api:v1.0.0 .
```

#### Étape 3 — Tests avant push
```bash
docker run --rm -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/menko_building \
  <username>/menko-building-api:latest
```

#### Étape 4 — Push sur Docker Hub
```bash
docker push <username>/menko-building-api:latest
docker push <username>/menko-building-api:v1.0.0
```

#### Étape 5 — Vérification
```bash
docker pull <username>/menko-building-api:latest
```

#### Convention de tags
```
<username>/menko-building-api:latest       → dernière version stable
<username>/menko-building-api:v1.0.0       → release finale phase 1
<username>/menko-building-api:v0.x.0       → release par phase
<username>/menko-building-api:dev          → image de développement (optionnel)
```

#### Script de release (à placer dans `scripts/release.sh`)
```bash
#!/bin/bash
VERSION=$1
if [ -z "$VERSION" ]; then echo "Usage: ./release.sh v1.0.0"; exit 1; fi
mvn clean package -DskipTests -Dmaven.repo.local=D:/.m2/repository
docker build -t <username>/menko-building-api:${VERSION} .
docker tag <username>/menko-building-api:${VERSION} <username>/menko-building-api:latest
docker push <username>/menko-building-api:${VERSION}
docker push <username>/menko-building-api:latest
echo "✅ Publié : menko-building-api:${VERSION}"
```

---

## WORKFLOW GIT OBLIGATOIRE

### Branches
- `main` — production uniquement (jamais travailler directement)
- `dev` — branche de développement active
- `feat/phase-X-nom` — features (merge vers dev)

### Commits conventionnels
```
feat(module): description courte
fix(module): description
refactor(module): description
test(module): description
docs(module): description
chore(module): description
```

### À chaque fin de phase
```bash
git add -A
git commit -m "feat(phase-X): description"
git push origin dev
# Créer un tag de release
git tag v0.X.0
git push origin v0.X.0
```

---

## QUALITÉ & VALIDATION OBLIGATOIRE

### Commandes à la fin de chaque phase
```bash
# Tout sur D:\ — passer le repo local Maven en paramètre
mvn clean test -Dmaven.repo.local=D:/.m2/repository
mvn clean verify -Dmaven.repo.local=D:/.m2/repository
mvn jacoco:report -Dmaven.repo.local=D:/.m2/repository
```

### Standards
- Couverture tests >= 80% (Jacoco)
- 0 warning compilation
- ArchUnit valide l'architecture
- Swagger accessible sur `/swagger-ui.html`
- `FRONTEND_CONTRACT.md` mis à jour
- `docs/frontend/integration-guide.md` mis à jour

---

## PHASES DE DÉVELOPPEMENT

> **Règle absolue : ne jamais coder plusieurs phases d'un coup. Attendre ma validation avant chaque nouvelle phase.**

### PHASE 1 — Fondations (COMMENCER ICI)
- Structure Maven multi-module
- Clean Architecture (packages + README par couche)
- Configuration Spring Boot + PostgreSQL
- Docker + docker-compose (volumes sur D:\)
- Flyway (`V1__init_schema.sql` : users, roles, permissions, refresh_tokens, audit_logs)
- JWT Security + Refresh Token
- RBAC de base (5 rôles + permissions)
- `ApiResponse<T>` + `GlobalExceptionHandler`
- Logging JSON structuré → `D:\menko-building\logs\`
- Swagger/OpenAPI complet
- Testcontainers + ArchUnit
- `CLAUDE.md` initial, `FRONTEND_CONTRACT.md` initial, `docs/frontend/` initial

**Livrable :** Backend qui démarre, JWT fonctionnel, Swagger sur `/swagger-ui.html`, ArchUnit vert.

### PHASE 2 — Projets & Missions
*(après validation phase 1)*
Modules : Gestion projets (Module 2) + Intervenants (Module 10) + début Audit (Module 13)

### PHASE 3 — Documents techniques
*(après validation phase 2)*
Module 3 : upload/download fichiers, stockage D:\, types documents

### PHASE 4 — Devis, Facturation & DQE
*(après validation phase 3)*
Modules 4 + 5 : devis, factures, DQE, calculs budget, export Excel/PDF

### PHASE 5 — Planning & Matériaux
*(après validation phase 4)*
Modules 6 + 7 + 8 : planning Gantt-ready, suivi matériaux, contrôle matériaux

### PHASE 6 — Logistique & Livraisons
*(après validation phase 5)*
Module 9 : fournisseurs, bons de livraison, mise à jour stock automatique

### PHASE 7 — Rapports, Dashboard & Notifications
*(après validation phase 6)*
Modules 11 + 12 + 14 : exports PDF/Excel, KPIs, SSE alertes

### PHASE 8 — Audit complet & Finalisation
*(après validation phase 7)*
Module 13 complet, webhooks, hardening sécurité, performance

### PHASE 9 — DevOps, Docker Hub & Documentation finale
*(après validation phase 8)*
- Dockerfile multi-stage optimisé
- docker-compose.prod.yml
- Script de release + push Docker Hub
- Documentation finale complète
- `docs/deploy/docker-guide.md` détaillé
- `docs/frontend/integration-guide.md` final

### PHASE 10 — Tests & Corrections
*(après validation phase 9)*
- Couverture tests >= 80% tous modules
- Tests d'intégration end-to-end
- Correction bugs

---

## LIVRABLES FINAUX

### Code
- Backend Spring Boot complet
- Tests unitaires + intégration (coverage >= 80%)
- Docker + docker-compose production-ready
- Image publiée sur Docker Hub

### Documentation
- `README.md` professionnel
- `CLAUDE.md` à jour
- `FRONTEND_CONTRACT.md` complet (tous endpoints)
- `CHANGELOG.md` (semantic versioning)
- `docs/frontend/integration-guide.md` — fiche technique complète équipe frontend
- `docs/frontend/auth-guide.md`
- `docs/frontend/rbac-matrix.md`
- `docs/frontend/error-codes.md`
- `docs/frontend/file-upload-guide.md`
- `docs/architecture/` — ADR + diagrammes
- `docs/api/` — Swagger JSON + Postman Collection
- `docs/deploy/docker-guide.md` — guide Docker Hub complet
- `docs/security/` — rapport sécurité

---

## DÉMARRAGE — INSTRUCTIONS

**PHASE 1 UNIQUEMENT.**

Avant d'écrire la moindre ligne de code, présente-moi :

1. La structure Maven multi-module proposée (arborescence complète)
2. Le schéma des tables phase 1 (users, roles, permissions, refresh_tokens, audit_logs)
3. La liste des endpoints phase 1 avec méthode, URL, rôle requis
4. Le contenu du `docker-compose.yml` avec les volumes sur `D:\`

**Attends ma validation de ce plan avant de générer du code.**