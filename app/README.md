# app

## Overview
Spring Boot application bootstrap, root composition container, global security filter chain, Redisson configuration, and API documentation export tooling.

## Interface
- `[ChatApp.kt:ChatApp]`: Application entrypoint annotated with `@SpringBootApplication`.
- `[SecurityConfig.kt:SecurityConfig]`: Spring Security filter chain definition, endpoint authorization rules, stateless session management, and `contractJson()` bean (`ContractJson`).
- `[JwtAuthenticationFilter.kt:JwtAuthenticationFilter]`: Servlet filter authenticating Bearer JWT access tokens into Spring `SecurityContext`.
- `[TrustedProxyFilter.kt:TrustedProxyFilter]` & `[TrustedProxyConfig.kt:TrustedProxyConfig]`: Reverse proxy header validator and `@ConfigurationProperties(prefix = "trusted-proxy")` config ensuring IP resolution integrity for rate limiters.
- `[RedisConfig.kt:RedisConfig]`: Redisson Spring cache manager bean configuration (`RedissonSpringCacheManager`),
  bounding `CacheNames.MESSAGES` to `200` entries and `30m` TTL.
- `[OpenApiConfig.kt:OpenApiConfig]`: SpringDoc OpenAPI 3.1.0 metadata and Bearer authentication scheme configuration.
- `[PostmanCollectionGenerator.kt:PostmanCollectionGenerator]`: Generator converting OpenAPI documentation into runnable Postman collection files.

## Invariants
- Composition root depending on `:common`, `:user`, `:chat`, `:notification`, and `:contract:{common,auth,chat}`.
- Stateless HTTP sessions: `SessionCreationPolicy.STATELESS`.
- CSRF disabled for stateless REST/WebSocket APIs.
- Reverse proxy headers trusted only when origin IP matches trusted subnet rules.
- Production profile (`application-prod.yaml`) exposes Actuator `/actuator/health/{liveness,readiness}` probes
  (permitted internally, blocked externally by Caddy), disables SpringDoc/Swagger UI, and configures HikariCP for Neon
  scale-to-zero (`minimum-idle: 0`, `tcpKeepAlive: false`).

## Side Effects
- Binds server HTTP port (default 8080) and initializes database connection pool (HikariCP).
- Exports `docs/openapi.json` and `docs/nerochat.postman_collection.json`.

## Local E2E Infrastructure (`e2e` Profile)

- Prerequisites: start Postgres, Redis, RabbitMQ, and Mailpit via
  `docker compose -f docker-compose.e2e.yml up -d --wait` from repository root (`docker-compose.e2e.yml`).
- Launch command: `./gradlew :app:bootRun --args='--spring.profiles.active=dev,e2e'`.
- `application-e2e.yaml` overrides cloud TLS/STARTTLS defaults for loopback containers (unencrypted AMQP/SMTP,
  `create_namespaces: true`, non-production JWT/OTP secrets, IP rate limiting disabled).

## Verification
- Run all `:app` unit, Golden Wire parity (`BackendGoldenWireTest`), and container-backed integration tests (skipped automatically if Docker is unavailable): `./gradlew :app:test --rerun-tasks`
- Run only Testcontainers integration tests (`PostgreSQL`, `Redis`, `RabbitMQ` tagged `@Tag("integration")`): `./gradlew :app:integrationTest --rerun-tasks`
- Full clean verification gate across all modules: `./scripts/verify.sh clean`
