# Decisions

## 2026-10-27: Spring Boot 3.5.16 instead of 4.x
Matches the course material line for line. Upgrade to 4.x once the core features are in place.

## 2026-10-27: Flyway owns the schema
Hibernate runs with `ddl-auto: validate`, so every schema change is a versioned, reviewable SQL migration.

## 2026-10-27: Postgres through Spring Boot Docker Compose support
`spring-boot-docker-compose` starts `docker-compose.yml` on `spring-boot:run` and wires the datasource, so there is no hand-written connection config for local runs.

## 2026-10-27: Testcontainers instead of H2 for tests
Tests run against the same Postgres version as local development, so SQL and migrations behave identically.

## 2026-12-04: One service, 10-day scope
Kafka, Redis and a service split are deferred. A complete, tested single service is a stronger portfolio piece than a half-working distributed one.

## 2026-12-04: Stateless JWT auth via Spring Security resource server
Tokens are HS256 JWTs signed with a secret from `BIDDA_JWT_SECRET`, issued by `TokenService` and verified by Spring Security's OAuth2 resource server support. No server-side sessions, so any instance can verify any request. Passwords are stored as BCrypt hashes.

## 2026-12-04: Errors as RFC 9457 problem details
`ApiExceptionHandler` turns `ApiException` and constraint violations into `application/problem+json` responses with the right status code.

## 2026-12-04: Auction keeps a denormalized price summary
`auctions` stores `current_price`, `highest_bidder_id` and `bid_count` alongside the bid history (added on Day 3). Listing pages read one row per auction instead of aggregating bids on every request.

## 2026-12-04: Own `PageResponse` and entity graphs for listings
List endpoints return a small `PageResponse` record instead of serializing Spring's `Page` (whose JSON shape is not stable). Repository queries use `@EntityGraph` to load seller and highest bidder in the same query, avoiding N+1 selects.
