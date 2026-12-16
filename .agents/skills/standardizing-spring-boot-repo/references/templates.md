# Templates for Standardizing a Spring Boot Repo

Adapt placeholders (`<project-name>`, `<java-version>`, `<context-path>`, `<docker-image>`, `<port>`, etc.) to match the target repository's `build.gradle`, `settings.gradle`, `Dockerfile`, and `application.properties`.

## 1. GitHub Actions CI (`.github/workflows/ci.yml`)

```yaml
name: <Project Name> CI

on:
  push:
    branches:
      - main
  pull_request:
    types: [opened, synchronize, reopened]

permissions:
  contents: read

concurrency:
  group: ${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: ${{ github.event_name == 'pull_request' }}

jobs:
  build:
    name: Build and analyze
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v6.1.0

      - name: Set up JDK <java-version>
        uses: actions/setup-java@v5.7.0
        with:
          java-version: <java-version>
          distribution: 'temurin'
          cache: 'gradle'

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Build and test
        run: ./gradlew build --no-daemon

      - name: Build and Push Docker Image
        if: github.event_name == 'push' && github.ref == 'refs/heads/main'
        uses: mr-smithers-excellent/docker-build-push@v6.11
        with:
          image: <docker-namespace>/<image-name>
          tags: latest
          registry: docker.io
          username: ${{ secrets.DOCKER_USERNAME }}
          password: ${{ secrets.DOCKER_PASSWORD }}
```

## 2. Dependabot (`.github/dependabot.yml`)

```yaml
version: 2
updates:
  - package-ecosystem: "gradle"
    directory: "/"
    schedule:
      interval: "weekly"
      day: "saturday"
      time: "10:00"
      timezone: "Asia/Manila"
    ignore:
      - dependency-name: "*"
        update-types: ["version-update:semver-major"]
    groups:
      gradle-dependencies:
        patterns:
          - "*"
    commit-message:
      prefix: "chore(deps)"

  - package-ecosystem: "github-actions"
    directory: "/"
    schedule:
      interval: "weekly"
      day: "saturday"
      time: "10:00"
      timezone: "Asia/Manila"
    ignore:
      - dependency-name: "*"
        update-types: ["version-update:semver-major"]
    groups:
      github-actions:
        patterns:
          - "*"
    commit-message:
      prefix: "chore(ci)"

  - package-ecosystem: "docker"
    directory: "/"
    schedule:
      interval: "weekly"
      day: "saturday"
      time: "10:00"
      timezone: "Asia/Manila"
    ignore:
      - dependency-name: "*"
        update-types: ["version-update:semver-major"]
    groups:
      docker-dependencies:
        patterns:
          - "*"
    commit-message:
      prefix: "chore(docker)"
```

## 3. `.gitignore` and `.dockerignore`

### `.gitignore`
```gitignore
# Gradle-specific
.gradle
**/build/
!**/src/**/build/

# Maven
.mvn/

# Gradle Wrapper
!gradle-wrapper.jar
!gradle-wrapper.properties

# IDEs
### IntelliJ IDEA ###
.idea/
*.iws
*.iml
*.ipr

### VS Code ###
.vscode/

# Environment
.env
.env.*
!.env.example

# Logs
*.log

# OS Files
.DS_Store
Thumbs.db

# Others
HELP.md
```
*(If keeping placeholder directories like `src/main/resources/folder/`, verify whether the keep file is `.gitkeep` or `.git-keep` and match the negation rule exactly.)*

### `.dockerignore`
```dockerignore
# Ignore everything
*

# Allow only the packaged application JAR
!/build/libs/<jar-name>.jar
```

## 4. Environment & Spring Properties

### Standard Frontend `ALLOWED_ORIGINS` (No Spaces After Commas)
Covers Next.js/Nuxt/CRA/Docusaurus (`3000`), Vite preview (`4173`), Angular/Ember (`4200`), Astro (`4321`), Vite/SvelteKit/Remix/Qwik (`5173`), Storybook (`6006`), Gatsby (`8000`, `9000`), Vue CLI (`8080`), plus extra local slots (`4201`, `5174`, `5175`):
```text
http://localhost:3000,http://localhost:4173,http://localhost:4200,http://localhost:4201,http://localhost:4321,http://localhost:5173,http://localhost:5174,http://localhost:5175,http://localhost:6006,http://localhost:8000,http://localhost:8080,http://localhost:9000
```

### `src/main/resources/application.properties` Pattern
Use `${VAR:default}` for every env-backed setting so the app starts zero-config in dev:
```properties
server.port=${PORT:8090}
spring.application.name=<project-name>
server.servlet.context-path=/<context-path>

logging.level.<base-package>=${LOG_LEVEL:DEBUG}

management.endpoints.access.default=read_only
management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=always

spring.servlet.multipart.max-file-size=${MAX_FILE_SIZE:3MB}
spring.servlet.multipart.max-request-size=${MAX_FILE_SIZE:3MB}
server.tomcat.max-swallow-size=-1

spring.threads.virtual.enabled=true

allowed-origins=${ALLOWED_ORIGINS:http://localhost:3000,http://localhost:4173,http://localhost:4200,http://localhost:4201,http://localhost:4321,http://localhost:5173,http://localhost:5174,http://localhost:5175,http://localhost:6006,http://localhost:8000,http://localhost:8080,http://localhost:9000}

springdoc.api-docs.enabled=${SPRING_OPENAPI_ENABLED:true}
springdoc.swagger-ui.enabled=${SPRING_OPENAPI_ENABLED:true}
```

### `src/test/resources/application.properties` Pattern
Avoid empty `VAR=` overrides; set only explicit test values:
```properties
SPRING_OPENAPI_ENABLED=false
LOG_LEVEL=INFO
```

## 5. Production Docker Compose (`deployment/prod/docker-compose.yaml`)

```yaml
services:
  <service-name>:
    image: <docker-namespace>/<image-name>:${IMAGE_TAG:-latest}
    container_name: ${CONTAINER_NAME:-<service-name>}
    restart: unless-stopped
    user: "${UID:-1000}:${GID:-1000}"
    read_only: true
    security_opt:
      - no-new-privileges:true
    cap_drop:
      - ALL
    environment:
      - TZ=${TZ:-Asia/Manila}
      - JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75.0
      - PORT=${PORT:?PORT is required}
      - MAX_FILE_SIZE=${MAX_FILE_SIZE:-3MB}
      - LOG_LEVEL=${LOG_LEVEL:-INFO}
      - ALLOWED_ORIGINS=${ALLOWED_ORIGINS:?ALLOWED_ORIGINS is required}
      - SPRING_OPENAPI_ENABLED=${SPRING_OPENAPI_ENABLED:-false}
    ports:
      - "${PORT}:${PORT}"
    networks:
      - app-network
    tmpfs:
      - /tmp:size=64m
    deploy:
      resources:
        limits:
          memory: 512M
          cpus: "1.0"
    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "5"
    healthcheck:
      test: [ "CMD", "wget", "-q", "-O", "/dev/null", "http://127.0.0.1:${PORT}/<context-path>/actuator/health" ]
      interval: 30s
      timeout: 10s
      retries: 3
      start_period: 30s

networks:
  app-network:
    name: ${NETWORK_NAME:-prod-<service-name>-network}
    external: false
```

## 6. `README.md` Section Checklist

Include these sections in order using repo-relative links (never local `file:///` paths) and generic placeholders (`/path/to/...`):
1. **Title & Summary** (runtime, framework, core purpose)
2. **Tech Stack** (Java version, Spring Boot, Gradle wrapper version, key libraries, static analysis)
3. **Prerequisites** (JDK version, Docker & Docker Compose, Git; note Gradle wrapper)
4. **Project Structure** (`deployment/dev/`, `deployment/prod/`, `src/main/`, `src/test/`, `build.gradle`, `Dockerfile`; note `.env` files are gitignored and copied from `.env.example`)
5. **Configuration & Environment Variables** (tables for app vars with dev defaults `8090` and prod examples `8091`, plus Docker Compose vars including `IMAGE_TAG=latest` and `UID`/`GID` ownership guidance)
6. **Setup & Running in Development Mode** (zero-config defaults, `cp` / PowerShell `Copy-Item` commands for `deployment/dev/.env`, IDE run instructions for `<MainApplication>` loading `deployment/dev/.env` in Run Configurations — omit manual terminal `bootRun` commands; health check `http://localhost:8090/<context-path>/actuator/health` expecting `{"status":"UP"}` + dev Swagger UI URL)
7. **Setup & Running in Production Mode (Docker)** (`cp deployment/prod/.env.example deployment/prod/.env`, checklist of required/key settings including `ALLOWED_ORIGINS`, `UID`/`GID` via `id -u`/`id -g` for non-root `read_only: true` containers, `PORT=8091`, `IMAGE_TAG=latest`, `SPRING_OPENAPI_ENABLED=false`; host volume prep if applicable; `docker compose pull` then `docker compose up -d`; `ps`, `logs -f`, prod health check `http://localhost:8091/<context-path>/actuator/health` expecting `{"status":"UP"}`; day-2 `docker compose down` and `docker compose pull && docker compose up -d`; omit local Docker build instructions)
8. **Access API Endpoints Easily** (single line for dev Swagger UI: `http://localhost:8090/<context-path>/swagger-ui/index.html`; omit prod Swagger UI, `Build & Test`, `API Overview`, and Postman links)

## 7. `AGENTS.md` & `BRIEF.md` Outlines

Derive both files directly from the inspected repository (`build.gradle`, source packages, `application.properties`, `deployment/`, and `.agents/skills/`):

### `AGENTS.md`
Keep short and operational (for AI coding agents):
1. **Stack & Commands:** Java version, Spring Boot version, build/test wrapper commands (`./gradlew build`, `.\gradlew.bat build`), and enforced static analysis (e.g., Error Prone + NullAway scope).
2. **Architecture & Conventions:** Package-by-feature layout, constructor injection, DTO/record vs domain rules, validation & error-handling conventions.
3. **Critical Invariants & Security:** Project-specific rules (e.g., path traversal/symlink guards, MIME verification, secret/env handling, never commit `.env`).
4. **Testing & Skills:** Unit vs integration test conventions and pointers to `.agents/skills/`.

### `BRIEF.md`
Keep high-level and scannable (for humans returning to the project):
1. **Purpose & Scope:** One-paragraph summary of what the service does and does not do.
2. **Core Flows & Endpoints:** Main modules, request/response lifecycle, and storage/external integrations.
3. **Key Design Decisions:** Notable trade-offs and security/reliability choices made in the codebase.
4. **Operations Snapshot:** Dev (`8090`) vs prod (`8091` Docker Compose) entry points, required env vars, and known gotchas.
