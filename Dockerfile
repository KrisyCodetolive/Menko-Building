# syntax=docker/dockerfile:1.4
# Docker 23+ (BuildKit activé par défaut) ou DOCKER_BUILDKIT=1

# ─── Stage 1 : Build ────────────────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Copier les POM d'abord — Docker invalide uniquement ce layer si un POM change
COPY pom.xml .
COPY domain/pom.xml         domain/
COPY application/pom.xml    application/
COPY infrastructure/pom.xml infrastructure/
COPY presentation/pom.xml   presentation/
COPY bootstrap/pom.xml      bootstrap/

# Cache BuildKit : /root/.m2 persiste entre builds → évite le re-download des dépendances
RUN --mount=type=cache,target=/root/.m2 \
    mvn dependency:go-offline -q

COPY domain/src         domain/src
COPY application/src    application/src
COPY infrastructure/src infrastructure/src
COPY presentation/src   presentation/src
COPY bootstrap/src      bootstrap/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn clean package -DskipTests -q

# ─── Stage 2 : Runtime ──────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS app

LABEL org.opencontainers.image.title="Menko Building API" \
      org.opencontainers.image.description="Plateforme de gestion de projets et chantiers BTP" \
      org.opencontainers.image.vendor="Menko Building" \
      org.opencontainers.image.version="1.0.0"

# Utilisateur non-root — le processus Java ne tourne jamais en root
RUN addgroup -S menko && adduser -S menko -G menko

WORKDIR /app

COPY --from=builder --chown=menko:menko /app/bootstrap/target/*.jar app.jar
RUN mkdir -p logs uploads && chown -R menko:menko /app

USER menko

VOLUME ["/app/logs", "/app/uploads"]
EXPOSE 8080

# Spring Actuator /health — vérifie que l'application est UP avant d'accepter du trafic
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
