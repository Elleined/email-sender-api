# Email Sender API

A lightweight REST API built with Java 25 and Spring Boot 4.2.1 for sending simple emails, emails with file attachments, and time-bound one-time password (OTP) verification emails via SMTP.

## Tech Stack

- **Language:** Java 25 (Temurin)
- **Framework:** Spring Boot 4.2.1 (`spring-boot-starter-webmvc`, `spring-boot-starter-mail`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`)
- **Build Tool:** Gradle 9.9.4 (via Gradle Wrapper)
- **API Docs:** Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui` 3.3.0)
- **Static Analysis:** Google Error Prone 2.54.0, Uber NullAway 0.14.4, JSpecify 1.0.1
- **Testing:** JUnit 6, Spring Boot Test (`spring-boot-starter-test`, `spring-boot-starter-webmvc-test`), GreenMail JUnit 5 (`2.1.18`)
- **Concurrency:** Java Virtual Threads (`spring.threads.virtual.enabled=true`) + `@Async` mail dispatch

## Prerequisites

- **JDK 25** (Eclipse Temurin recommended)
- **Docker & Docker Compose** (for production deployment)
- **Git**

> Gradle is included via the wrapper (`./gradlew` / `.\gradlew.bat`), so a global Gradle installation is not required.

## Project Structure

```text
email-sender-api/
├── deployment/
│   ├── dev/
│   │   ├── .env.example          # Development environment template
│   │   └── .env                  # Local dev env (gitignored; copy from .env.example)
│   └── prod/
│       ├── .env.example          # Production environment template
│       ├── .env                  # Local prod env (gitignored; copy from .env.example)
│       └── docker-compose.yml    # Hardened production Compose stack
├── src/
│   ├── main/
│   │   ├── java/com/elleined/emailsenderapi/
│   │   └── resources/application.properties
│   └── test/
│       ├── java/com/elleined/emailsenderapi/
│       └── resources/application.properties
├── build.gradle
├── Dockerfile
└── settings.gradle
```

> `.env` files are gitignored so credentials are never committed. Always create your local `.env` by copying the corresponding `.env.example`.

## Configuration & Environment Variables

### Application Variables

| Variable | Description | Dev Default | Prod Example |
| :--- | :--- | :--- | :--- |
| `PORT` | HTTP server port | `8090` | `8091` |
| `APP_NAME` | Application display name used in OTP email templates | `My Development Email Sender` | `My Production Email Sender` |
| `MAIL_USERNAME` | SMTP sender email address (e.g., Gmail address) | `""` | `your-email@gmail.com` |
| `MAIL_PASSWORD` | SMTP password or Gmail App Password | `""` | `your-app-password` |
| `MAX_FILE_SIZE` | Maximum multipart attachment & request size | `3MB` | `3MB` |
| `LOG_LEVEL` | Logging level for `com.elleined.emailsenderapi` | `DEBUG` | `INFO` |
| `ALLOWED_ORIGINS` | Comma-separated CORS origins (**no spaces after commas**) | Localhost frontend ports (`3000`, `4173`, `4200`–`4201`, `4321`, `5173`–`5175`, `6006`, `8000`, `8080`, `9000`) | Same or production frontend URL(s) |
| `ALLOWED_METHODS` | Comma-separated allowed CORS HTTP methods | `POST` | `POST` |
| `HEALTH_SHOW_DETAILS` | Actuator `/actuator/health` detail visibility | `always` | `never` |
| `SPRING_OPENAPI_ENABLED` | Enable/disable `/v3/api-docs` and Swagger UI | `true` | `false` |

> **Gmail App Password (SMTP Token):** `smtp.gmail.com` requires a 16-character Google App Password rather than your regular Google account password:
> 1. Go to your [Google Account](https://myaccount.google.com/) and ensure **2-Step Verification** is turned on under **Security**.
> 2. In the search bar, search for **App passwords** (or open **Security** → **2-Step Verification** → **App passwords**).
> 3. Enter a custom app name (e.g., `email-sender-api`) and click **Create**.
> 4. Copy the generated 16-character password (without spaces) and set it as `MAIL_PASSWORD` in your `.env` file.

### Production Docker Compose Variables

| Variable | Description | Default |
| :--- | :--- | :--- |
| `IMAGE_TAG` | Docker image tag for `elleined/email-sender-api` | `latest` |
| `CONTAINER_NAME` | Container name | `email-sender-api` |
| `NETWORK_NAME` | Docker bridge network name | `prod-email-sender-api-network` |
| `TZ` | Container timezone | `Asia/Manila` |
| `UID` / `GID` | Host user/group IDs for non-root container execution | `1000` / `1000` |

## Setup & Running in Development Mode

`src/main/resources/application.properties` provides zero-config `${VAR:default}` fallbacks for local development on port `8090`. To configure real SMTP credentials:

1. Copy the development environment template:
   - **macOS / Linux:**
     ```bash
     cp deployment/dev/.env.example deployment/dev/.env
     ```
   - **Windows (PowerShell):**
     ```powershell
     Copy-Item deployment/dev/.env.example deployment/dev/.env
     ```
2. Edit `deployment/dev/.env` and set `MAIL_USERNAME` and `MAIL_PASSWORD`.
3. Open the project in your IDE (e.g., IntelliJ IDEA), edit the Run Configuration for `EmailSenderApiApplication`, and point its environment file / variables to `deployment/dev/.env`.
4. Run `EmailSenderApiApplication` from your IDE.
5. Verify the service is healthy:
   ```bash
   curl http://localhost:8090/api/v2/email-sender-api/actuator/health
   ```
   Expected response: `{"status":"UP"}`

## Setup & Running in Production Mode (Docker)

1. Navigate to `deployment/prod` and create `.env` from the template:
   ```bash
   cd deployment/prod
   cp .env.example .env
   ```
2. Edit `deployment/prod/.env` and verify the required settings:
   - `MAIL_USERNAME` and `MAIL_PASSWORD` (required)
   - `ALLOWED_ORIGINS` (required; comma-separated with **no spaces**)
   - `APP_NAME` (required)
   - `PORT=8091` (required)
   - `IMAGE_TAG=latest`
   - `SPRING_OPENAPI_ENABLED=false`
   - `UID` and `GID` matching your host user (`id -u` / `id -g`) so the non-root, `read_only: true` container runs cleanly.
3. Pull the image and start the container:
   ```bash
   docker compose pull
   docker compose up -d
   ```
4. Verify the container status, logs, and health endpoint:
   ```bash
   docker compose ps
   docker compose logs -f
   curl http://localhost:8091/api/v2/email-sender-api/actuator/health
   ```
   Expected response: `{"status":"UP"}`
5. **Day-2 Operations:**
   - Stop the service:
     ```bash
     docker compose down
     ```
   - Update to the latest image:
     ```bash
     docker compose pull && docker compose up -d
     ```

## Access API Endpoints Easily

- **Swagger UI (Dev):** http://localhost:8090/api/v2/email-sender-api/swagger-ui/index.html

---

## Code Quality

[![Quality gate status](https://sonarcloud.io/api/project_badges/measure?project=Elleined_email-sender-api&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=Elleined_email-sender-api)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_email-sender-api&metric=reliability_rating)](https://sonarcloud.io/summary/new_code?id=Elleined_email-sender-api)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_email-sender-api&metric=security_rating)](https://sonarcloud.io/summary/new_code?id=Elleined_email-sender-api)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=Elleined_email-sender-api&metric=sqale_rating)](https://sonarcloud.io/summary/new_code?id=Elleined_email-sender-api)