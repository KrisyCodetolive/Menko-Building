# Menko Building API

Plateforme de gestion de projets et chantiers BTP — **API-first**, construite avec Spring Boot 3 / Java 21.

[![Java](https://img.shields.io/badge/Java-21-blue)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.1-brightgreen)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-336791)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-23%2B-2496ED)](https://www.docker.com/)

---

## Sommaire

- [Vue d'ensemble](#vue-densemble)
- [Stack technique](#stack-technique)
- [Architecture](#architecture)
- [Démarrage rapide](#démarrage-rapide)
- [Modules fonctionnels](#modules-fonctionnels)
- [Sécurité & RBAC](#sécurité--rbac)
- [Documentation](#documentation)
- [Développement local](#développement-local)
- [Déploiement Docker Hub](#déploiement-docker-hub)

---

## Vue d'ensemble

**Menko Building** est la filiale BTP du Groupe Menko Holding. Cette API REST couvre l'intégralité du cycle de vie des chantiers : de l'étude technique à la facturation, en passant par le planning, les matériaux et la logistique.

L'API est consommée par :
- L'application web (équipe frontend séparée)
- Les services internes Menko Building
- Les partenaires via webhooks

**Contrainte principale :** tous les fichiers (logs, uploads, builds, caches) sont stockés sur le disque **D:** — jamais sur C:.

---

## Stack technique

| Catégorie | Technologie |
|---|---|
| **Language** | Java 21 (records, sealed classes, pattern matching) |
| **Framework** | Spring Boot 3.4.1 |
| **Build** | Maven multi-module |
| **Base de données** | PostgreSQL 15 + Flyway |
| **Sécurité** | Spring Security 6 · JWT (15 min) · Refresh Token (7j) · Bucket4j |
| **ORM** | Spring Data JPA + Hibernate · Specification API |
| **API docs** | SpringDoc OpenAPI 3 (Swagger UI) |
| **Mapping** | MapStruct |
| **Fichiers** | Apache Tika · iText7 · Apache POI |
| **Cache** | Caffeine (dashboard KPIs) |
| **Tests** | JUnit 5 · Mockito · Testcontainers · ArchUnit |
| **Observabilité** | SLF4J/Logback JSON · Spring Actuator · Micrometer |
| **Conteneurisation** | Docker (BuildKit multi-stage) · docker-compose |

---

## Architecture

Le projet suit la **Clean Architecture + Hexagonale (Ports & Adapters)**, organisé en 5 modules Maven :

```
menko-building/
├── domain/          → Entités métier pures, Value Objects, interfaces Ports, exceptions
├── application/     → Implémentations des UseCases, services applicatifs
├── infrastructure/  → JPA, sécurité JWT, stockage fichiers, SSE, webhooks, config Spring
├── presentation/    → Controllers REST, DTOs, MapStruct mappers, GlobalExceptionHandler
└── bootstrap/       → Point d'entrée Spring Boot, assembly des modules
```

**Règles strictes :**
- 0 logique métier dans les controllers, DTOs, entities JPA
- Entities JPA et Domain Models sont deux classes distinctes
- Les calculs (DQE, budget, quantités restantes) vivent dans le domaine

---

## Démarrage rapide

### Prérequis

- Docker Desktop 23+ (configuré pour stocker les données sur `D:\docker-data\`)
- Java 21 + Maven 3.9+ (pour le développement uniquement)

### Lancer en local (Docker)

```bash
# Depuis D:\menko-building\
docker-compose up -d

# Vérifier que tout démarre
docker-compose ps
docker-compose logs -f app
```

**Services disponibles :**

| Service | URL |
|---|---|
| API REST | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Actuator Health | http://localhost:8080/actuator/health |
| Adminer (BDD dev) | http://localhost:8081 |

### Premier appel API

```bash
# Connexion — renvoie accessToken + refreshToken
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@menko-building.com","password":"Admin@123"}'
```

---

## Modules fonctionnels

| Module | Description | Endpoints |
|---|---|---|
| **1 — Auth & Sécurité** | JWT, refresh, reset password, verrouillage compte | `/api/v1/auth/**`, `/api/v1/users/**` |
| **2 — Projets** | CRUD projets, affectation équipe, isolation par projet | `/api/v1/projects/**` |
| **3 — Documents** | Upload multipart, versioning, token de téléchargement | `/api/v1/documents/**` |
| **4 — Devis & Facturation** | Workflow devis, génération factures, suivi paiements | `/api/v1/devis/**`, `/api/v1/factures/**` |
| **5 — DQE** | Détail quantitatif estimatif, versioning, import/export Excel | `/api/v1/dqe/**` |
| **6 — Planning** | Phases d'exécution, données Gantt-ready, alertes retard | `/api/v1/projects/{id}/planning/**` |
| **7 — Matériaux** | Déclaration, utilisations progressives, alerte seuil bas | `/api/v1/materiaux/**` |
| **8 — Contrôle** | Contrôles qualité, statut CONFORME/NON_CONFORME, export PDF | `/api/v1/controles/**` |
| **9 — Logistique** | Fournisseurs, bons de livraison, mise à jour stock auto | `/api/v1/fournisseurs/**`, `/api/v1/livraisons/**` |
| **10 — Intervenants** | Répertoire par projet, rôles, coordonnées | `/api/v1/projects/{id}/intervenants/**` |
| **11 — Rapports** | Export PDF/Excel/CSV : avancement, matériaux, financier | `/api/v1/rapports/**` |
| **12 — Dashboard** | KPIs globaux, alertes actives, avancement par projet | `/api/v1/dashboard/**` |
| **13 — Audit** | Journal de toutes les modifications, logs de sécurité | `/api/v1/audit/**` |
| **14 — Notifications** | In-app + SSE temps réel, scheduler quotidien 8h | `/api/v1/notifications/**` |
| **Webhooks** | Notifications sortantes HMAC-SHA256 vers systèmes tiers | `/api/v1/webhooks/**` |

---

## Sécurité & RBAC

### Rôles

| Rôle | Accès |
|---|---|
| `ADMIN` | Total — gestion comptes, paramétrage, webhooks |
| `RESPONSABLE_PROJET` | Création/gestion projets, validation documents et devis |
| `CHEF_CHANTIER` | Suivi quotidien, matériaux, planning (projets affectés uniquement) |
| `RESPONSABLE_LOGISTIQUE` | Livraisons, stocks, bons de livraison (projets affectés uniquement) |
| `DIRECTION` | Lecture rapports, tableau de bord global |

### Hardening

- Verrouillage compte après 5 tentatives (déverrouillage auto 30 min ou manuel ADMIN)
- Rate limiting Bucket4j sur `/auth/login` et `/auth/forgot-password`
- Headers de sécurité HTTP : `HSTS`, `CSP`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy`
- Validation MIME par magic bytes (Apache Tika) — résistant au renommage
- Refresh Token rotation + stockage hashé SHA-256 en base
- Actuator protégé : `/health` public, tout le reste → `ADMIN` uniquement

---

## Documentation

### Pour l'équipe frontend

| Document | Description |
|---|---|
| [FRONTEND_CONTRACT.md](FRONTEND_CONTRACT.md) | Tous les endpoints, schémas JSON, codes d'erreur |
| [docs/frontend/integration-guide.md](docs/frontend/integration-guide.md) | Guide d'intégration complet (auth, pagination, upload, SSE) |
| [docs/frontend/auth-guide.md](docs/frontend/auth-guide.md) | Flux JWT, refresh token, logout |
| [docs/frontend/rbac-matrix.md](docs/frontend/rbac-matrix.md) | Matrice rôles/permissions |
| [docs/frontend/error-codes.md](docs/frontend/error-codes.md) | Tous les codes d'erreur métier |
| [docs/frontend/file-upload-guide.md](docs/frontend/file-upload-guide.md) | Upload multipart, types acceptés |
| [docs/frontend/websocket-events.md](docs/frontend/websocket-events.md) | Événements SSE temps réel |
| [docs/frontend/pagination-guide.md](docs/frontend/pagination-guide.md) | Format de pagination |

### Pour DevOps / déploiement

| Document | Description |
|---|---|
| [docs/deploy/docker-guide.md](docs/deploy/docker-guide.md) | Guide complet Docker Hub (build, push, déploiement) |
| [.env.prod.example](.env.prod.example) | Template variables d'environnement production |
| [CHANGELOG.md](CHANGELOG.md) | Historique des versions (semantic versioning) |

---

## Développement local

### Build Maven (sans Docker)

```bash
# Compiler et tester
mvn clean verify -Dmaven.repo.local=D:/.m2/repository

# Build uniquement (sans tests)
mvn clean package -DskipTests -Dmaven.repo.local=D:/.m2/repository

# Rapport de couverture Jacoco
mvn jacoco:report -Dmaven.repo.local=D:/.m2/repository
# → Résultat dans bootstrap/target/site/jacoco/index.html
```

### Variables d'environnement pour le run local (hors Docker)

```properties
SPRING_PROFILES_ACTIVE=dev
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/menko_building
SPRING_DATASOURCE_USERNAME=menko
SPRING_DATASOURCE_PASSWORD=menko_pass
APP_JWT_SECRET=dev-secret-minimum-32-characters-long
APP_ADMIN_EMAIL=admin@menko-building.com
APP_ADMIN_PASSWORD=Admin@123
STORAGE_PATH=D:/menko-building/uploads
```

### Logs

Les logs JSON structurés sont écrits dans `D:\menko-building\logs\`.
Format : `{"timestamp":"...","level":"INFO","logger":"...","message":"...","traceId":"..."}`

---

## Déploiement Docker Hub

### Release automatisée

```powershell
# Windows
.\scripts\release.ps1 v1.0.0

# Linux / WSL
./scripts/release.sh v1.0.0
```

Le script effectue : Maven build → Docker build (BuildKit) → tag `:vX.Y.Z` + `:latest` → push Docker Hub → tag Git.

### Déploiement en production

```bash
# Préparer les variables
cp .env.prod.example .env.prod
# Renseigner toutes les valeurs dans .env.prod

# Démarrer
docker-compose -f docker-compose.prod.yml --env-file .env.prod up -d
```

Voir [docs/deploy/docker-guide.md](docs/deploy/docker-guide.md) pour le guide complet.

---

## Convention de commits

```
feat(module): description courte
fix(module): description
refactor(module): description
test(module): description
docs(module): description
chore(module): description
```

---

*Menko Building API — Menko Holding BTP Division*
