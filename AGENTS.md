# AGENTS.md

Operational guide for AI coding agents working in `email-sender-api`.

## Stack & Commands

- **Runtime & Framework:** Java 25, Spring Boot 4.2.1 (`spring-boot-starter-webmvc`), Gradle 9.9.4 wrapper, Virtual Threads enabled.
- **Build & Test:**
  - Linux/macOS: `./gradlew build`
  - Windows: `.\gradlew.bat build`
- **Static Analysis (Enforced):**
  - Google Error Prone `2.54.0` + Uber NullAway `0.14.4` (`CheckSeverity.ERROR`) on package `com.elleined`.
  - JSpecify `1.0.1` is on the compile classpath; NullAway is disabled only on `*test*` compile tasks.
  - Keep all `src/main/java` code NullAway-clean (no unannotated nullable returns/parameters/fields).

## Architecture & Conventions

- **Package Layout:** Single-package service under `com.elleined.emailsenderapi` (`MailController`, `OTPController`, `MailService`, `OTPMessage`, `CORSConfig`, `ExceptionController`, `EmailSenderApiApplication`).
- **Context Path:** Fixed at `/api/v2/email-sender-api` (`server.servlet.context-path=/api/v2/email-sender-api`).
- **Dependency Injection:** Constructor injection only.
- **DTOs:** Use Java `record` types (see `OTPMessage`).
- **Validation & Error Handling:**
  - Bean validation constraints (`@NotBlank`, `@Email`, `@Positive`, `@Max`) are declared on controller parameters (`@Validated` on `MailController` and `OTPController`) so invalid requests fail synchronously with `400 Bad Request` before `@Async` dispatch.
  - Global exception mapping lives in `ExceptionController` (`@ControllerAdvice`) handling `BindException`, `ConstraintViolationException`, `IllegalArgumentException`, and `IOException`.
- **Async Mail Delivery:** `MailService.send(...)` methods are `@Async` (`@EnableAsync` on `EmailSenderApiApplication`) and catch/log `MessagingException` inside the async boundary.

## Critical Invariants & Security

- **CORS Parsing:** `CORSConfig` (in `com.elleined.emailsenderapi.config`) injects `allowed-origins` and `allowed-methods` as `List<String>` with a `transform(...)` helper that trims whitespace and filters out blank entries. Keep commas tight in `.env.example` (`ALLOWED_ORIGINS`, `ALLOWED_METHODS=POST`).
- **OTP Generation:** Always use the injected `SecureRandom` bean—never `java.util.Random` or `Math.random()`.
- **Environment & Secrets:**
  - `src/main/resources/application.properties` uses `${VAR:default}` fallbacks so dev and Spring context loads work zero-config.
  - Never commit `.env` or `.env.*` files (only `.env.example` templates are tracked).
  - Production `deployment/prod/docker-compose.yml` runs non-root (`UID`/`GID`), `read_only: true`, `cap_drop: [ALL]`, `no-new-privileges:true`, with `/tmp` tmpfs.

## Testing & Skills

- **Unit Tests (`*Test.java`):** `@WebMvcTest` (`org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`) for controllers (`MailControllerTest`, `OTPControllerTest`) and Mockito unit tests for services (`MailServiceTest`).
- **Integration Tests (`*IntegrationTest.java`):** `@SpringBootTest(webEnvironment = RANDOM_PORT)` with `@AutoConfigureMockMvc` (`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`) and GreenMail (`com.icegreen:greenmail-junit5`) listening on `127.0.0.1:3025` configured in `src/test/resources/application.properties`.
- **Project Skills:** Refer to `.agents/skills/` (`java-springboot`, `spring-boot-testing`, `java-junit`, `java-typescript-tests`, `code-review-improvements`, `springboot-security`, `spring-boot-openapi-documentation`) for framework, testing, review, security, and OpenAPI patterns.
