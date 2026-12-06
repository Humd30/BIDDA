# Progress

- 2026-10-27: Scaffolded `auction-service` (Spring Boot 3.5.16, Java 21, Maven wrapper) with PostgreSQL via Docker Compose, Flyway and a Testcontainers context test.
- 2026-10-27: Verified `auction-service` starts locally: Docker Compose starts Postgres 17, Flyway connects with no migrations, Tomcat on 8080.
- 2026-11-13: Phase 0a task 1: console auction model (`Auction`, `Bid` record, `AuctionStatus`) with bid validation rules.
- 2026-12-04: Scope cut to a 10-day single-service plan. Day 1: users table (V1), register/login with JWT, `/api/v1/users/me`, problem-detail errors, auth integration tests.
- 2026-12-04: Day 2: auctions table (V2), create/list/search/view/cancel endpoints, paged responses, auction integration tests.
- 2026-12-04: Day 3: listing details (category, condition, city, start time) and bids table (V3), row-locked bidding with anti-sniping, public bid history, bid flow and 20-thread concurrency tests.
- 2026-12-04: Day 4: drafts with 3-10 photo uploads and publish (V4), photo serving, scheduler that starts/ends auctions, seller dashboard (`/me/selling`), my bids (`/me/bids`), photo/dashboard/scheduler tests.
- 2026-12-06: Day 5: full-text search with stemming, phrases and ranking (V5), filters (category, condition, city, price, status) and sorting, filter options endpoint, live auction updates over STOMP WebSockets, search and live-update tests.
- 2026-12-06: Day 6: buyer frontend: home page with search, filters, sorting and pagination; live auction page with gallery, countdown, quick bids, outbid/won notices and real-time bid history; my bids; login and registration; CSP header; static page tests.
- 2026-12-06: Day 7: seller dashboard (summary tiles, status filters, cancel), sell form (details, 3-10 photo drop zone with previews, scheduling) driving draft/upload/publish, photo ids in responses, field-level validation errors, demo data profile.
- 2026-12-06: Day 8: multi-stage Dockerfile (layered jar, non-root), compose.yaml running app + Postgres with required secrets, startup validation of the JWT secret, graceful shutdown, GitHub Actions CI (tests + image build).
- 2026-12-06: Day 9: README with screenshots, CI badge, architecture diagram, run instructions and API table; OpenAPI docs and Swagger UI; collapsible filters on phones.
