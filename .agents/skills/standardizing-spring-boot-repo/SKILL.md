---
name: standardizing-spring-boot-repo
description: Use when refactoring, modernizing, or onboarding-proofing a Java/Gradle Spring Boot service with Docker Compose, CI, Dependabot, environment templates, or documentation.
---

# Standardizing a Spring Boot Repository

## Overview

Apply a consistent baseline across project AI skills, `AGENTS.md` & `BRIEF.md`, CI, dependency updates, Git/Docker ignore rules, zero-config Spring properties, hardened production Docker Compose, developer onboarding docs, and GitHub repository topics without breaking local `.env` files or test suites.

Reference templates live in [references/templates.md](./references/templates.md).

## Workflow

Inspect `build.gradle`, `settings.gradle`, `Dockerfile`, `src/main/resources/application.properties`, `src/test/resources/application.properties`, `.github/`, and `deployment/` before editing so every name, port, Java version, context path, and JAR filename matches the target project.

### 1. Install Project AI Skills

Install the companion Spring Boot, testing, security, and OpenAPI skills into the target repository (`.agents/skills/` and `skills-lock.json`):

```bash
npx skills add github/awesome-copilot -s java-springboot spring-boot-testing java-junit -p -y
npx skills add affaan-m/ecc -s springboot-security -p -y
npx skills add giuseppe-trisciuoglio/developer-kit -s spring-boot-openapi-documentation -p -y
```

*(Omit skills not applicable to the project—for example, `spring-boot-openapi-documentation` if the service does not use Springdoc.)*

### 2. Git Ignore, Docker Ignore & Env Tracking

1. Update `.gitignore`:
   - Ignore `.gradle`, `**/build/` (with `!**/src/**/build/`), `.mvn/`, `.idea/`, `.vscode/`, `.env`, `.env.*`, and un-ignore `!.env.example` and Gradle wrapper files.
   - Remove unused IDE sections (e.g., STS, NetBeans).
   - Verify any keep-file negation (`!.gitkeep` vs `!.git-keep`) matches the actual filename on disk.
2. Untrack local artifacts from Git without deleting them from disk:
   ```bash
   git rm -r --cached .gradle/ .mvn/
   git rm --cached deployment/dev/.env deployment/prod/.env
   ```
   *(Skip any path not currently tracked in `git ls-files`.)*
3. Update `.dockerignore` to ignore `*` and allow only `!/build/libs/<jar-name>.jar` (removing nonexistent paths like `!/docker`).
4. Create `deployment/dev/.env.example` (`PORT=8090`) and `deployment/prod/.env.example` (`PORT=8091`, `IMAGE_TAG=latest`) with generic host paths (`/path/to/...`), never personal home paths.

### 3. CI & Dependabot

1. Rename `.github/workflows/gradle.yml` to `.github/workflows/ci.yml` if still named `gradle.yml`.
2. Add `permissions: contents: read`, PR-only `concurrency` cancellation (`cancel-in-progress: ${{ github.event_name == 'pull_request' }}`), and `./gradlew build --no-daemon`.
3. Replace `mr-smithers-excellent/docker-build-push` with the official Docker actions ([build-and-push-action](https://github.com/marketplace/actions/build-and-push-docker-images)), keeping the `push`-to-`main` `if:` guard:
   ```yaml
   - name: Log in to Docker Hub
     if: github.event_name == 'push' && github.ref == 'refs/heads/main'
     uses: docker/login-action@v3
     with:
       username: ${{ secrets.DOCKER_USERNAME }}
       password: ${{ secrets.DOCKER_PASSWORD }}

   - name: Build and Push Docker Image
     if: github.event_name == 'push' && github.ref == 'refs/heads/main'
     uses: docker/build-push-action@v6
     with:
       context: .
       push: true
       tags: <owner>/<image>:latest
   ```
4. Update `.github/dependabot.yml` with `gradle`, `github-actions`, and `docker` ecosystems:
   - Weekly schedule (`saturday`, `10:00`, `Asia/Manila` or repo timezone)
   - Ignore `version-update:semver-major`
   - Group updates and set commit prefixes: `chore(deps)`, `chore(ci)`, `chore(docker)`.

### 4. Spring Properties & CORS

1. In `src/main/resources/application.properties`:
   - Remove unused properties whose dependencies are absent in `build.gradle` (e.g., unused `eureka.client.service-url.defaultZone`).
   - Add dev-ready `${VAR:default}` fallbacks (`PORT:8090`, `LOG_LEVEL:DEBUG`, `ALLOWED_ORIGINS`, `SPRING_OPENAPI_ENABLED:true`) so IDE runs work zero-config.
   - Standardize dev port to `8090` and prod port to `8091` across `application.properties`, `deployment/dev/.env*`, `deployment/prod/.env*`, and `README.md`.
   - Default `ALLOWED_ORIGINS` (and update dev/prod `.env` + `.env.example`) to the standard comma-separated frontend list with **no spaces** (from [references/templates.md](./references/templates.md)).
   - Remove `CONTEXT_PATH` from `.env`/`.env.example` if `server.servlet.context-path` is fixed.
2. In `src/test/resources/application.properties`:
   - Remove empty placeholder workarounds (`PORT=`, `LOG_LEVEL=`, `ALLOWED_ORIGINS=`) and keep only explicit test overrides (plus any `@Value("${ENV_VAR}")` keys referenced directly by integration tests).

### 5. Production Docker Compose Hardening

In `deployment/prod/docker-compose.yaml`:
- Change `restart: always` to `restart: unless-stopped`.
- Run non-root (`user: "${UID:-1000}:${GID:-1000}"`), `read_only: true`, `security_opt: [no-new-privileges:true]`, `cap_drop: [ALL]`, and `tmpfs: [/tmp:size=64m]`.
- Parameterize `TZ=${TZ:-Asia/Manila}` and remove `/etc/localtime` and `/etc/timezone` bind mounts.
- Set `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75.0`, `deploy.resources.limits` (`memory`, `cpus`), and `json-file` log rotation (`max-size: "10m"`, `max-file: "5"`).
- Require critical vars (`${VAR:?message}`) and default optional vars (`${VAR:-default}`).
- Fix healthcheck to probe `http://127.0.0.1:${PORT}/<context-path>/actuator/health` with `wget -q -O /dev/null` (not `wget --spider` against `${CONTAINER_NAME}`).
- Remove redundant `ipam: driver: default`.

### 6. Onboarding `README.md`, `AGENTS.md`, & `BRIEF.md`

1. Rewrite `README.md` following the streamlined section checklist in [references/templates.md](./references/templates.md): tech stack, prerequisites, structure (noting gitignored `.env` files), env var tables (`8090` dev, `8091` prod, `IMAGE_TAG=latest`, `UID`/`GID` ownership), self-contained IDE-only dev steps (with `.env` copy commands and `{"status":"UP"}` health check), self-contained prod Docker steps (`docker compose pull`, `UID`/`GID` ownership check, `up -d`, day-2 stop/update commands, omitting local Docker build), and a single-line dev Swagger UI link under `Access API Endpoints Easily` (omitting prod Swagger UI, `Build & Test`, `API Overview`, and Postman links).
2. Generate `AGENTS.md` and `BRIEF.md` at the repository root based on the inspected project context (see [references/templates.md](./references/templates.md)):
   - `AGENTS.md`: concise AI agent instructions covering stack/build commands, Error Prone/NullAway or static analysis rules, package layout & coding conventions, security/domain invariants, test rules, and installed `.agents/skills/` references.
   - `BRIEF.md`: concise high-level project brief summarizing service purpose, core endpoints/flows, key architectural & security decisions, environment/deployment layout, and maintenance gotchas.

### 7. GitHub Repository Topics

If the repository has a GitHub remote and `gh` CLI is available:

1. Inspect existing topics first so nothing curated is lost:
   ```bash
   gh repo view <owner>/<repo> --json repositoryTopics
   ```
2. Derive concise, lowercase hyphenated topics directly from the inspected project context (e.g., `java`, `spring-boot`, `rest-api`, `gradle`, `docker`, domain/feature keywords, notable libraries/analyzers such as `openapi`, `virtual-threads`, `nullaway`, and `ai-assisted` / `ai-skills` when `.agents/skills/` is installed), staying within GitHub's 20-topic limit.
3. Add only the new topics with `--add-topic` to preserve existing ones:
   ```bash
   gh repo edit <owner>/<repo> --add-topic <topic1> --add-topic <topic2>
   ```

## Verification

- Check `.agents/skills/` and `skills-lock.json` to confirm the companion project skills are installed.
- Run `git status` and `git ls-files` to confirm `.env`, `.gradle/`, and `.mvn/` are untracked while `.env.example` files are ready to commit, and local `.env` files still exist on disk.
- Run `./gradlew build` (or `.\gradlew.bat build` on Windows) to verify compilation, static analysis, and tests pass without needing `.env` loaded.
- Check `README.md`, `AGENTS.md`, `BRIEF.md`, and `.env.example` for stale defaults, personal filesystem paths, or `file:///` links.
- Run `gh repo view <owner>/<repo> --json repositoryTopics` (when applicable) to confirm the repository topics reflect the project context and stay within 20 topics.

## Common Mistakes

| Mistake | Fix |
| :--- | :--- |
| Spaces after commas in `ALLOWED_ORIGINS` | `@Value("#{'${allowed-origins}'.split(',')}")` does not trim whitespace; keep commas tight |
| Adding `.env` to `.gitignore` without untracking | Tracked `.env` stays tracked until `git rm --cached` runs |
| Empty `PORT=` or `MAX_FILE_SIZE=` in test properties | Rely on `${VAR:default}` in main properties; set real values in test properties |
| `wget --spider http://${CONTAINER_NAME}:...` in healthcheck | Use `wget -q -O /dev/null http://127.0.0.1:${PORT}/...` |
| Hardcoding `file-server-api` JAR or context path | Read `settings.gradle`, `Dockerfile`, and `application.properties` in the target repo |
