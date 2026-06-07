# ============================================================
# Menko Building API — Script de release (Windows PowerShell)
# Usage : .\scripts\release.ps1 v1.0.0 [-SkipTests] [-PushOnly]
# ============================================================
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Version,

    [switch]$SkipTests,
    [switch]$PushOnly
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

# --- Fonctions log ---
function Log-Info    { param($m) Write-Host "[INFO]  $m" -ForegroundColor Cyan }
function Log-Success { param($m) Write-Host "[OK]    $m" -ForegroundColor Green }
function Log-Warn    { param($m) Write-Host "[WARN]  $m" -ForegroundColor Yellow }
function Log-Error   { param($m) Write-Host "[ERROR] $m" -ForegroundColor Red; exit 1 }

# --- Variables ---
$DockerImage = if ($env:DOCKER_IMAGE) { $env:DOCKER_IMAGE } else { "ismael04/menko-building-api" }
$MavenRepo   = if ($env:MAVEN_REPO)   { $env:MAVEN_REPO }   else { "D:/.m2/repository" }

# --- Validation version ---
if ($Version -notmatch '^v\d+\.\d+\.\d+$') {
    Log-Error "Format de version invalide : '$Version'. Format attendu : v1.0.0"
}

Log-Info "Release Menko Building API — version $Version"
Write-Host "────────────────────────────────────────────────────────"

# --- Vérifications pré-release ---
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Log-Error "Docker n'est pas installé ou non disponible dans le PATH"
}

try {
    docker info | Out-Null
} catch {
    Log-Error "Docker daemon n'est pas démarré. Lancez Docker Desktop."
}

if (-not $PushOnly -and -not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Log-Error "Maven n'est pas installé ou non disponible dans le PATH"
}

# --- Build Maven ---
if (-not $PushOnly) {
    if ($SkipTests) {
        Log-Warn "Tests désactivés (-SkipTests)"
        Log-Info "Build Maven..."
        mvn clean package -DskipTests "-Dmaven.repo.local=$MavenRepo" -q
        if ($LASTEXITCODE -ne 0) { Log-Error "Build Maven échoué" }
    } else {
        Log-Info "Build Maven + tests..."
        mvn clean verify "-Dmaven.repo.local=$MavenRepo" -q
        if ($LASTEXITCODE -ne 0) { Log-Error "Build Maven/tests échoué" }
    }
    Log-Success "Build Maven terminé"

    # --- Build image Docker ---
    $CreatedAt = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
    Log-Info "Build image Docker ${DockerImage}:${Version}..."
    $env:DOCKER_BUILDKIT = "1"
    docker build `
        --label "org.opencontainers.image.version=$Version" `
        --label "org.opencontainers.image.created=$CreatedAt" `
        -t "${DockerImage}:${Version}" `
        -t "${DockerImage}:latest" `
        .
    if ($LASTEXITCODE -ne 0) { Log-Error "Build Docker échoué" }
    Log-Success "Image construite : ${DockerImage}:${Version}"
}

# --- Push Docker Hub ---
Log-Info "Push vers Docker Hub..."
docker push "${DockerImage}:${Version}"
if ($LASTEXITCODE -ne 0) { Log-Error "Push Docker Hub échoué pour le tag $Version" }
docker push "${DockerImage}:latest"
if ($LASTEXITCODE -ne 0) { Log-Error "Push Docker Hub échoué pour le tag latest" }
Log-Success "Publié : ${DockerImage}:${Version}"
Log-Success "Publié : ${DockerImage}:latest"

# --- Tag Git ---
try {
    git rev-parse --git-dir | Out-Null
    $tagExists = git tag -l $Version
    if (-not $tagExists) {
        git tag $Version
        Log-Success "Tag Git créé : $Version"
        Log-Info "Pour pousser le tag : git push origin $Version"
    } else {
        Log-Warn "Tag Git $Version existe déjà, ignoré"
    }
} catch {
    Log-Warn "Pas de dépôt Git détecté, tag ignoré"
}

Write-Host "────────────────────────────────────────────────────────"
Log-Success "Release $Version terminée avec succès !"
Write-Host ""
Write-Host "  Image  : ${DockerImage}:${Version}"
Write-Host "  Latest : ${DockerImage}:latest"
Write-Host ""
Write-Host "  Déploiement :"
Write-Host "  `$env:APP_VERSION='$Version'; docker-compose -f docker-compose.prod.yml up -d"
