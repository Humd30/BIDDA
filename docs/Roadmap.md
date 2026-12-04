# Roadmap

Scope: one well-built `auction-service` (no Kafka, Redis or service split for now).

- [x] Phase 0: Project skeleton (Spring Boot, PostgreSQL via Docker Compose, Flyway)
- [x] Phase 0a: Core Java console auction prototype
- [x] Day 1: Users, register/login with JWT, error handling, tests
- [ ] Day 2: Auctions: create, list, view
- [ ] Day 3: Bidding that stays correct under concurrent bids
- [ ] Day 4: Scheduler closes auctions, anti-sniping extension
- [ ] Day 5: Live bid updates over WebSockets
- [ ] Day 6-7: Frontend (HTML/JS served by Spring)
- [ ] Day 8: Dockerfile, full docker-compose, GitHub Actions CI
- [ ] Day 9: OpenAPI docs, README, polish
- [ ] Later: Spring AI listing assistant, Redis, Kafka, notification service
