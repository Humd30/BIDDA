# Progress

- 2026-10-27: Scaffolded `auction-service` (Spring Boot 3.5.16, Java 21, Maven wrapper) with PostgreSQL via Docker Compose, Flyway and a Testcontainers context test.
- 2026-10-27: Verified `auction-service` starts locally: Docker Compose starts Postgres 17, Flyway connects with no migrations, Tomcat on 8080.
- 2026-11-13: Phase 0a task 1: console auction model (`Auction`, `Bid` record, `AuctionStatus`) with bid validation rules.
