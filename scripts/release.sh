#!/bin/bash
# ============================================================
# Menko Building API — Script de release (Linux/macOS/WSL)
# Usage : ./scripts/release.sh v1.0.0 [--skip-tests] [--push-only]
# ============================================================
set -euo pipefail

# --- Couleurs ---
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

log_info()    { echo -e "${BLUE}[INFO]${NC}  $1"; }
log_success() { echo -e "${GREEN}[OK]${NC}    $1"; }
log_warn()    { echo -e "${YELLOW}[WARN]${NC}  $1"; }
log_error()   { echo -e "${RED}[ERROR]${NC} $1"; exit 1; }

# --- Variables ---
VERSION="${1:-}"
SKIP_TESTS=false
PUSH_ONLY=false
DOCKER_IMAGE="${DOCKER_IMAGE:-ismael04/menko-building-api}"
MAVEN_REPO="${MAVEN_REPO:-D:/.m2/repository}"

# --- Parse arguments ---
for arg in "$@"; do
  case "$arg" in
    --skip-tests) SKIP_TESTS=true ;;
    --push-only)  PUSH_ONLY=true ;;
  esac
done

# --- Validation version ---
if [ -z "$VERSION" ]; then
  log_error "Version manquante. Usage : ./scripts/release.sh v1.0.0"
fi

if [[ ! "$VERSION" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  log_error "Format de version invalide : '$VERSION'. Format attendu : v1.0.0"
fi

log_info "Release Menko Building API — version ${VERSION}"
echo "────────────────────────────────────────────────────────"

# --- Vérifications pré-release ---
if ! command -v docker &> /dev/null; then
  log_error "Docker n'est pas installé ou non disponible dans le PATH"
fi

if ! docker info &> /dev/null; then
  log_error "Docker daemon n'est pas démarré"
fi

if ! command -v mvn &> /dev/null && [ "$PUSH_ONLY" = false ]; then
  log_error "Maven n'est pas installé ou non disponible dans le PATH"
fi

# --- Vérifier connexion Docker Hub ---
log_info "Vérification de la connexion Docker Hub..."
if ! docker login --help &> /dev/null; then
  log_error "Impossible de contacter Docker Hub"
fi

# --- Build Maven ---
if [ "$PUSH_ONLY" = false ]; then
  log_info "Build Maven..."
  if [ "$SKIP_TESTS" = true ]; then
    log_warn "Tests désactivés (--skip-tests)"
    mvn clean package -DskipTests -Dmaven.repo.local="${MAVEN_REPO}" -q
  else
    log_info "Exécution des tests..."
    mvn clean verify -Dmaven.repo.local="${MAVEN_REPO}" -q
  fi
  log_success "Build Maven terminé"

  # --- Build image Docker ---
  log_info "Build image Docker ${DOCKER_IMAGE}:${VERSION}..."
  DOCKER_BUILDKIT=1 docker build \
    --label "org.opencontainers.image.version=${VERSION}" \
    --label "org.opencontainers.image.created=$(date -u +%Y-%m-%dT%H:%M:%SZ)" \
    -t "${DOCKER_IMAGE}:${VERSION}" \
    -t "${DOCKER_IMAGE}:latest" \
    .
  log_success "Image construite : ${DOCKER_IMAGE}:${VERSION}"
fi

# --- Push Docker Hub ---
log_info "Push vers Docker Hub..."
docker push "${DOCKER_IMAGE}:${VERSION}"
docker push "${DOCKER_IMAGE}:latest"
log_success "Publié sur Docker Hub : ${DOCKER_IMAGE}:${VERSION}"
log_success "Publié sur Docker Hub : ${DOCKER_IMAGE}:latest"

# --- Tag Git ---
if git rev-parse --git-dir &> /dev/null; then
  if git tag "$VERSION" 2>/dev/null; then
    log_success "Tag Git créé : ${VERSION}"
    log_info "Pour pousser le tag : git push origin ${VERSION}"
  else
    log_warn "Tag Git ${VERSION} existe déjà, ignoré"
  fi
fi

echo "────────────────────────────────────────────────────────"
log_success "Release ${VERSION} terminée avec succès !"
echo ""
echo "  Image  : ${DOCKER_IMAGE}:${VERSION}"
echo "  Latest : ${DOCKER_IMAGE}:latest"
echo ""
echo "  Déploiement :"
echo "  APP_VERSION=${VERSION} docker-compose -f docker-compose.prod.yml up -d"
