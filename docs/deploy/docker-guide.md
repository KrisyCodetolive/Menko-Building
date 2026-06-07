# Guide de déploiement Docker — Menko Building API

## Sommaire

1. [Prérequis](#1-prérequis)
2. [Configuration Docker](#2-configuration-docker)
3. [Développement local](#3-développement-local)
4. [Build de l'image de production](#4-build-de-limage-de-production)
5. [Publication sur Docker Hub](#5-publication-sur-docker-hub)
6. [Déploiement en production](#6-déploiement-en-production)
7. [Scripts de release automatisés](#7-scripts-de-release-automatisés)
8. [Variables d'environnement](#8-variables-denvironnement)
9. [Surveillance et maintenance](#9-surveillance-et-maintenance)
10. [Résolution de problèmes](#10-résolution-de-problèmes)

---

## 1. Prérequis

### Logiciels requis

| Outil | Version minimale | Rôle |
|---|---|---|
| Docker Desktop | 23.0+ | BuildKit activé par défaut |
| Java | 21 (LTS) | Développement local uniquement |
| Maven | 3.9+ | Build local uniquement |
| Git | 2.x | Gestion du code source |

### Configuration disque (CRITIQUE)

Tous les fichiers doivent rester sur le disque **D:**

```
D:\menko-building\        ← Répertoire projet
D:\menko-building\logs\   ← Logs applicatifs
D:\menko-building\uploads\← Fichiers uploadés
D:\.m2\                   ← Repository Maven local
D:\docker-data\           ← Données Docker (images, volumes)
```

**Configurer Docker Desktop pour utiliser D: :**
1. Docker Desktop → Settings → Resources → Advanced
2. Disk image location : `D:\docker-data`
3. Apply & Restart

---

## 2. Configuration Docker

### BuildKit (requis pour le cache Maven)

Le `Dockerfile` utilise `--mount=type=cache` (BuildKit syntax 1.4).
Docker 23+ active BuildKit par défaut. Pour les versions antérieures :

```bash
# Linux/macOS/WSL
export DOCKER_BUILDKIT=1

# Windows PowerShell
$env:DOCKER_BUILDKIT = "1"
```

### Vérifier la version Docker

```bash
docker version
# Client: Engine version doit être >= 23.0
```

---

## 3. Développement local

### Démarrage rapide

```bash
# Depuis D:\menko-building\
docker-compose up -d

# Vérifier que tout est UP
docker-compose ps
```

### Services disponibles en dev

| Service | URL | Identifiants |
|---|---|---|
| API Spring Boot | http://localhost:8080 | — |
| Swagger UI | http://localhost:8080/swagger-ui.html | — |
| Adminer (BDD) | http://localhost:8081 | menko / menko_pass |
| Actuator Health | http://localhost:8080/actuator/health | — |

### Logs en temps réel

```bash
# Tous les services
docker-compose logs -f

# Application uniquement
docker-compose logs -f app
```

### Arrêter l'environnement de dev

```bash
# Arrêter les conteneurs (données conservées)
docker-compose down

# Arrêter ET supprimer les volumes (reset complet)
docker-compose down -v
```

---

## 4. Build de l'image de production

### Build manuel

```bash
# Depuis D:\menko-building\
# Windows PowerShell
$env:DOCKER_BUILDKIT = "1"
docker build -t menko/menko-building-api:v1.0.0 -t menko/menko-building-api:latest .

# Linux / WSL
DOCKER_BUILDKIT=1 docker build \
  -t menko/menko-building-api:v1.0.0 \
  -t menko/menko-building-api:latest \
  .
```

### Durée de build

| Situation | Durée estimée |
|---|---|
| Premier build (téléchargement dépendances Maven) | 5–10 min |
| Build suivant (cache BuildKit actif) | 1–3 min |
| Build après changement de code uniquement | < 1 min |

### Vérifier l'image construite

```bash
docker images menko/menko-building-api
# REPOSITORY                  TAG       IMAGE ID       SIZE
# menko/menko-building-api   v1.0.0    abc123         ~200MB

# Inspecter les labels OCI
docker inspect menko/menko-building-api:v1.0.0 --format '{{json .Config.Labels}}'
```

### Test rapide de l'image

```bash
# Démarrer avec une base PostgreSQL locale
docker run --rm -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/menko_building \
  -e SPRING_DATASOURCE_USERNAME=menko \
  -e SPRING_DATASOURCE_PASSWORD=menko_pass \
  -e APP_JWT_SECRET=test-secret-minimum-32-characters-long \
  -e APP_ADMIN_EMAIL=admin@test.com \
  -e APP_ADMIN_PASSWORD=Admin@123 \
  menko/menko-building-api:latest
```

---

## 5. Publication sur Docker Hub

### Connexion initiale

```bash
docker login -u <votre-username-dockerhub>
# Saisir le mot de passe ou token d'accès Docker Hub
```

**Recommandé :** utiliser un Access Token (pas le mot de passe principal).
Créer sur https://hub.docker.com → Account Settings → Security → New Access Token

### Push manuel

```bash
docker push menko/menko-building-api:v1.0.0
docker push menko/menko-building-api:latest
```

### Convention de tags

| Tag | Signification |
|---|---|
| `latest` | Dernière version stable en production |
| `v1.0.0` | Release de la phase finale |
| `v0.9.0` | Release phase 9 (DevOps) |
| `v0.x.0` | Releases intermédiaires par phase |
| `dev` | Image de développement (optionnel, non stable) |

### Vérifier après push

```bash
# Télécharger depuis Docker Hub pour confirmer
docker pull menko/menko-building-api:v1.0.0

# Voir les tags disponibles sur Hub
docker manifest inspect menko/menko-building-api:v1.0.0
```

---

## 6. Déploiement en production

### Étape 1 — Préparer le fichier `.env.prod`

```bash
# Copier le template
cp .env.prod.example .env.prod

# Éditer et renseigner toutes les valeurs
notepad .env.prod   # Windows
nano .env.prod      # Linux
```

Variables obligatoires à définir :

```env
DOCKER_IMAGE=menko/menko-building-api
APP_VERSION=v1.0.0
DB_URL=jdbc:postgresql://db:5432/menko_building
DB_USER=<utilisateur_postgres>
DB_PASSWORD=<mot_de_passe_fort>
JWT_SECRET=<secret_minimum_32_caracteres>
ADMIN_EMAIL=admin@menko-building.com
ADMIN_PASSWORD=<mot_de_passe_fort>
MAIL_HOST=smtp.votre-fournisseur.com
MAIL_USER=noreply@menko-building.com
MAIL_PASSWORD=<mot_de_passe_smtp>
FRONTEND_URL=https://app.menko-building.com
WEBHOOK_SECRET=<secret_hmac_32_caracteres>
```

**Générer des secrets forts :**

```bash
# Linux/WSL
openssl rand -hex 32   # pour JWT_SECRET et WEBHOOK_SECRET

# PowerShell
[System.Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

### Étape 2 — Démarrer en production

```bash
# Linux / WSL
docker-compose -f docker-compose.prod.yml --env-file .env.prod up -d

# Windows PowerShell
docker-compose -f docker-compose.prod.yml --env-file .env.prod up -d
```

### Étape 3 — Vérifier le démarrage

```bash
# État des conteneurs
docker-compose -f docker-compose.prod.yml ps

# Santé de l'API (attend que le healthcheck passe — environ 60s)
docker inspect menko-building-api --format '{{.State.Health.Status}}'
# Attendu : healthy

# Logs de démarrage
docker-compose -f docker-compose.prod.yml logs -f app
```

### Mise à jour vers une nouvelle version

```bash
# Télécharger la nouvelle image
docker pull menko/menko-building-api:v1.1.0

# Redémarrer avec la nouvelle version (zéro downtime si répliqué)
APP_VERSION=v1.1.0 docker-compose -f docker-compose.prod.yml --env-file .env.prod up -d

# Vérifier
docker-compose -f docker-compose.prod.yml ps
```

### Rollback rapide

```bash
# Revenir à la version précédente
APP_VERSION=v1.0.0 docker-compose -f docker-compose.prod.yml --env-file .env.prod up -d
```

---

## 7. Scripts de release automatisés

Les scripts dans `scripts/` automatisent le cycle complet : build Maven → build Docker → push Docker Hub → tag Git.

### Linux / WSL

```bash
# Rendre exécutable (une seule fois)
chmod +x scripts/release.sh

# Release complète (avec tests)
./scripts/release.sh v1.0.0

# Release rapide (sans tests — urgence uniquement)
./scripts/release.sh v1.0.0 --skip-tests

# Re-push uniquement (image déjà buildée localement)
./scripts/release.sh v1.0.0 --push-only
```

### Windows PowerShell

```powershell
# Release complète (avec tests)
.\scripts\release.ps1 v1.0.0

# Release rapide (sans tests)
.\scripts\release.ps1 v1.0.0 -SkipTests

# Re-push uniquement
.\scripts\release.ps1 v1.0.0 -PushOnly
```

### Variables d'environnement des scripts

```bash
# Surcharger l'image cible (utile pour Docker Hub personnel)
DOCKER_IMAGE=monusername/menko-building-api ./scripts/release.sh v1.0.0

# Surcharger le repo Maven
MAVEN_REPO=/custom/.m2 ./scripts/release.sh v1.0.0
```

---

## 8. Variables d'environnement

### Référence complète

| Variable | Obligatoire | Défaut | Description |
|---|---|---|---|
| `DOCKER_IMAGE` | Non | `menko/menko-building-api` | Nom de l'image Docker Hub |
| `APP_VERSION` | Non | `latest` | Tag de l'image à déployer |
| `APP_PORT` | Non | `8080` | Port exposé sur l'hôte |
| `DB_URL` | **Oui** | — | JDBC URL PostgreSQL |
| `DB_NAME` | Non | `menko_building` | Nom de la base |
| `DB_USER` | **Oui** | — | Utilisateur PostgreSQL |
| `DB_PASSWORD` | **Oui** | — | Mot de passe PostgreSQL |
| `JWT_SECRET` | **Oui** | — | Secret JWT (min. 32 chars) |
| `ADMIN_EMAIL` | **Oui** | — | Email du compte admin initial |
| `ADMIN_PASSWORD` | **Oui** | — | Mot de passe admin initial |
| `MAIL_HOST` | **Oui** | — | Serveur SMTP |
| `MAIL_PORT` | Non | `587` | Port SMTP |
| `MAIL_USER` | **Oui** | — | Identifiant SMTP |
| `MAIL_PASSWORD` | **Oui** | — | Mot de passe SMTP |
| `FRONTEND_URL` | **Oui** | — | URL frontend (CORS) |
| `WEBHOOK_SECRET` | **Oui** | — | Secret HMAC webhooks |

---

## 9. Surveillance et maintenance

### Healthcheck

L'image vérifie `/actuator/health` toutes les 30 secondes.

```bash
# État du healthcheck
docker inspect menko-building-api --format '{{json .State.Health}}'

# Historique des checks
docker inspect menko-building-api --format '{{range .State.Health.Log}}{{.Start}} — {{.ExitCode}}{{"\n"}}{{end}}'
```

### Métriques Prometheus

```
GET http://localhost:8080/actuator/prometheus
```

Compatible avec Prometheus + Grafana. Configurer un scrape job :

```yaml
# prometheus.yml
scrape_configs:
  - job_name: menko-building-api
    static_configs:
      - targets: ['localhost:8080']
    metrics_path: /actuator/prometheus
```

### Logs

Les logs JSON structurés sont dans `D:\menko-building\logs\`.
Rotation configurée dans `docker-compose.prod.yml` : max 50 MB × 5 fichiers.

```bash
# Suivre les logs en direct
docker logs -f menko-building-api

# Chercher une erreur spécifique
docker logs menko-building-api 2>&1 | grep '"level":"ERROR"'
```

### Nettoyage des anciennes images

```bash
# Supprimer les images non taguées (dangling)
docker image prune -f

# Supprimer toutes les images non utilisées
docker image prune -a -f

# Voir l'espace utilisé par Docker
docker system df
```

---

## 10. Résolution de problèmes

### Conteneur redémarre en boucle

```bash
# Voir les logs du dernier crash
docker logs menko-building-api --tail 50

# Cause fréquente : variable d'environnement manquante
docker inspect menko-building-api --format '{{range .Config.Env}}{{println .}}{{end}}'
```

### Healthcheck en état "unhealthy"

```bash
# Vérifier que l'actuator répond
docker exec menko-building-api wget -qO- http://localhost:8080/actuator/health

# Cause fréquente : start_period trop court (JVM lente au démarrage)
# Augmenter start_period dans docker-compose.prod.yml si nécessaire
```

### Erreur de connexion à la base de données

```bash
# Vérifier que le conteneur db est healthy
docker inspect menko-building-db --format '{{.State.Health.Status}}'

# Tester la connexion depuis le conteneur app
docker exec menko-building-api wget -qO- http://localhost:8080/actuator/health/db
```

### BuildKit non disponible

```
Error: failed to solve: ... --mount=type=cache requires BuildKit
```

```bash
# Windows PowerShell
$env:DOCKER_BUILDKIT = "1"
docker build ...

# Linux
DOCKER_BUILDKIT=1 docker build ...

# Ou mettre dans daemon.json :
{ "features": { "buildkit": true } }
```

### Port 8080 déjà utilisé

```bash
# Windows
netstat -ano | findstr :8080

# Changer le port dans .env.prod
APP_PORT=8090
```
