# Decisions

## 2026-10-27: Spring Boot 3.5.16 instead of 4.x
Matches the course material line for line. Upgrade to 4.x once the core features are in place.

## 2026-10-27: Flyway owns the schema
Hibernate runs with `ddl-auto: validate`, so every schema change is a versioned, reviewable SQL migration.

## 2026-10-27: Postgres through Spring Boot Docker Compose support
`spring-boot-docker-compose` starts `docker-compose.yml` on `spring-boot:run` and wires the datasource, so there is no hand-written connection config for local runs.

## 2026-10-27: Testcontainers instead of H2 for tests
Tests run against the same Postgres version as local development, so SQL and migrations behave identically.
