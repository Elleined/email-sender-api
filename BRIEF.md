# BRIEF.md

## Purpose & Scope

`email-sender-api` is a stateless Spring Boot 4.2.0 (Java 25) REST microservice that dispatches plain-text emails, multipart attachment emails, and 6-digit OTP verification emails over SMTP (`smtp.gmail.com:587` by default). It does not persist users, emails, or OTP state in a database—OTP verification and storage are left to the calling client/service.

## Core Flows & Endpoints

Base context path: `/api/v2/email-sender-api`

- `POST /api/v2/email-sender-api/simple` — Accepts `receiver`, `subject`, and `message` query/form parameters; validates inputs and queues an async email (`202 Accepted`).
- `POST /api/v2/email-sender-api/attachment` — Accepts `receiver`, `subject`, `message`, and a `MultipartFile` `attachment` (default max `3MB`); queues an async MIME email with attachment (`202 Accepted`).
- `POST /api/v2/email-sender-api/otp` — Accepts `receiver`, `subject`, and optional `plusExpirationSeconds` (default `60`); generates a 6-digit OTP using `SecureRandom`, sends the formatted verification email asynchronously, and returns `OTPMessage` (`receiver`, `subject`, `otp`, `expiration`) with `202 Accepted`.
- `GET /api/v2/email-sender-api/actuator/health` — Read-only Actuator health endpoint (`info` also exposed).

## Key Design Decisions

- **Async Delivery & Virtual Threads:** `spring.threads.virtual.enabled=true` paired with `@Async` on `MailService` keeps HTTP requests non-blocking while SMTP delivery runs in the background.
- **Compile-Time Null Safety:** Error Prone + NullAway (`CheckSeverity.ERROR` on `com.elleined`) enforce null safety at build time across main sources.
- **Controller-Level Validation:** Jakarta Bean Validation (`@NotBlank`, `@Email`, `@Positive`, `@Max`) is placed on `MailController` and `OTPController` (`@Validated`) so invalid inputs return `400 Bad Request` synchronously via `ExceptionController` before `@Async` mail dispatch.
- **Hardened Production Container:** `deployment/prod/docker-compose.yml` runs the Eclipse Temurin 25 Alpine image as non-root (`UID`/`GID`), with `read_only: true`, `cap_drop: [ALL]`, `no-new-privileges:true`, `tmpfs` on `/tmp`, resource limits, and `wget` healthcheck.

## Operations Snapshot

- **Development (`8090`):** Zero-config defaults in `src/main/resources/application.properties`; override SMTP credentials via `deployment/dev/.env` (copied from `deployment/dev/.env.example`) in IDE Run Configurations. Swagger UI is enabled by default at `/api/v2/email-sender-api/swagger-ui/index.html`.
- **Production (`8091`):** Deployed via `deployment/prod/docker-compose.yml` and `deployment/prod/.env` (copied from `deployment/prod/.env.example`) with `IMAGE_TAG=latest` and `SPRING_OPENAPI_ENABLED=false`.
- **Gotchas:**
  - `ALLOWED_ORIGINS` is split on `,` without trimming—never add spaces after commas.
  - Gmail SMTP requires a 16-character Google App Password rather than a regular account password.
