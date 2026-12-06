# Roadmap

Scope: one well-built `auction-service` (no Kafka, Redis or service split for now).

- [x] Phase 0: Project skeleton (Spring Boot, PostgreSQL via Docker Compose, Flyway)
- [x] Phase 0a: Core Java console auction prototype
- [x] Day 1: Users, register/login with JWT, error handling, tests
- [x] Day 2: Auctions: create, list, search, view, cancel
- [x] Day 3: Listing details (category, condition, city, start time), bids table, row-locked bidding, anti-sniping, concurrency test
- [x] Day 4: Draft listings with photo upload (3-10) and publish, scheduler starts/ends auctions and records winners, seller dashboard API, "my bids" API
- [x] Day 5: Full-text search with filters and sorting, live updates over WebSockets
- [x] Day 6: Buyer pages (browse/search, live auction page, my bids), login/register
- [ ] Day 7: Seller pages (dashboard, create listing with 3-10 photos)
- [ ] Day 8: Dockerfile, GitHub Actions CI
- [ ] Day 9: OpenAPI docs, README, polish
- [ ] Day 10: Buffer
- [ ] Later: Spring AI listing assistant, Redis, Kafka, notification service
