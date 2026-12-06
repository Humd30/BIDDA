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

## 2026-12-04: One account, buying and selling modes
Every user can buy and sell, like most marketplaces. The UI has separate Buying and Selling areas; the server rejects bids from an auction's own seller.

## 2026-12-04: Product decisions for the remaining days
- Sellers set start and end times; auctions are `SCHEDULED` until they start.
- Anti-sniping: a bid in the last 2 minutes extends the end by 2 minutes.
- Live bidding over WebSockets, pushed only after the bid transaction commits.
- Search uses PostgreSQL full-text search over title and description, combined with category, condition, city, price and status filters.
- Every listing needs at least 3 and at most 10 photos, stored on the server's disk. A listing starts as a `DRAFT`; the seller uploads photos, then publishes it, and publishing is rejected with fewer than 3.

## 2026-12-04: Pessimistic row lock for bids
`BidService.placeBid` loads the auction with `SELECT ... FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)`), checks the rules, updates the price and inserts the bid in one transaction. Concurrent bids on the same auction queue up for a few milliseconds instead of both passing the "higher than current price" check. Optimistic locking (`@Version`) would also be correct, but under a bidding war most requests would fail and need retries; a short row lock suits a hot, contended row better. A `UNIQUE (auction_id, amount)` constraint is a second safety net in the database. `BidConcurrencyTest` fires 20 simultaneous bids to prove it.

## 2026-12-04: Bidding rules
- Open for bids only between `starts_at` and `ends_at`, and not when cancelled or ended. Time is checked on every bid, so correctness does not depend on the scheduler running on time.
- First bid at least the starting price; later bids at least current price plus the minimum increment.
- Sellers cannot bid on their own auction; the current highest bidder cannot outbid themselves.
- Anti-sniping: a bid with less than 2 minutes left moves the end to 2 minutes after that bid.
- Bidder names are masked in public responses (`r***l`).

## 2026-12-04: Draft, photos, publish
New listings start as `DRAFT` and are visible only to their seller. Photos (3-10, JPEG/PNG/WebP, max 5 MB) can be added or removed only while drafting; `publish` checks the photo count and moves the listing to `SCHEDULED` or `ACTIVE`. File type is detected from the file's first bytes (magic numbers), not the client-supplied content type, so a renamed script cannot be stored as an image. Files are saved under random UUID names and served only if the name matches a strict pattern and exists in the database, which rules out path traversal.

## 2026-12-04: Lifecycle job
`AuctionLifecycleJob` runs every 5 seconds. Starting is a single bulk `UPDATE`. Ending locks each due auction row and re-checks `ends_at`, so a last-second anti-sniping bid that extended the auction is never cut off. Bidding itself also checks the time, so a slow job never lets a late bid in.

## 2026-12-04: Dashboards without N+1 queries
Seller dashboard counts come from one `GROUP BY status` query. "My bids" pages auctions with an `EXISTS` subquery and fetches the user's top bid per auction in one grouped query. Photo URLs for a page of auctions are loaded in one `IN (...)` query by `AuctionResponseMapper`.

## 2026-12-06: PostgreSQL full-text search
A generated `search_vector` column (title weighted above description) with a GIN index backs search. Queries use `websearch_to_tsquery`, so users get Google-style syntax: words are stemmed ("bikes" finds "bike"), quoted phrases must match exactly, and `-word` excludes. A title `ILIKE` fallback catches partial words like "iph". Results are ranked with `ts_rank`. The filtered, sorted page of ids is fetched with plain SQL, then the entities are loaded in one query and returned in the same order. A dedicated search engine (Elasticsearch, OpenSearch) is the next step only if this stops being fast enough.

## 2026-12-06: Live updates with STOMP over WebSocket
Viewers subscribe to `/topic/auctions/{id}`. Bids, cancellations and auction endings publish an `AuctionUpdate` event that is broadcast only after the database transaction commits (`@TransactionalEventListener`), so nobody ever sees a bid that was rolled back. The in-memory simple broker is enough for one instance; several instances would need a shared broker such as RabbitMQ or Redis. Clients may only subscribe to auction topics and can never publish, so nobody can push fake bids to other viewers.

## 2026-12-06: Plain HTML/JS frontend served by Spring
Pages live in `src/main/resources/static` with no build step. A small `el()` helper builds the DOM and always writes user content with `textContent`, never `innerHTML`, so listing titles or descriptions cannot inject scripts. A strict Content-Security-Policy (`script-src 'self'`, no inline scripts or styles) is a second line of defence. The JWT is kept in `localStorage`; that is acceptable only because of the two XSS defences above, and an `HttpOnly` cookie would be the next hardening step. The login redirect only accepts same-site paths, which blocks open redirects.

## 2026-12-06: Hand-written STOMP client
`live.js` speaks the few STOMP frames the page needs (CONNECT, SUBSCRIBE, MESSAGE) over the browser's native WebSocket, with exponential-backoff reconnects and a full reload after reconnecting so no missed bid is lost. This avoids a third-party script from a CDN.

## 2026-12-06: One "Sell" form over draft, upload, publish
The sell page hides the three API steps behind one Publish button: create the draft, upload each photo, publish. Photos are checked in the browser first (type, 5 MB, 3-10), and the server checks again. If anything fails after the draft exists, the page switches to that draft (`sell.html?id=`) so the seller retries without retyping or duplicating the listing.

## 2026-12-06: Demo data behind a Spring profile
`DemoDataLoader` only exists when the `demo` profile is active. It seeds three users and nine listings (live, ending in minutes, scheduled, ended) with generated photos and real bids, and does nothing if the data is already there. It never runs in production or in normal tests.

## 2026-12-06: Field-level validation messages
Bean Validation failures return `problem+json` with a detail like `password: size must be between 8 and 72`, so the UI and API clients can show which field is wrong.

## 2026-12-06: Container image
A multi-stage `Dockerfile` builds with the JDK and ships only a JRE. The jar is unpacked into Spring Boot layers (dependencies first, application code last) so rebuilding after a code change reuses the cached dependency layer. The container runs as a non-root user, and photos live on a mounted volume so they survive redeploys.

## 2026-12-06: Secrets are required, not defaulted, in production
The root `compose.yaml` refuses to start unless `POSTGRES_PASSWORD` and `BIDDA_JWT_SECRET` are set (from a git-ignored `.env`; `.env.example` documents them). `JwtProperties` is validated at startup: a secret shorter than 32 characters stops the app instead of failing on the first login, because HS256 needs at least 256 bits. The dev default in `application.yml` exists only for local runs and tests.

## 2026-12-06: CI on every push
GitHub Actions runs the full test suite (`./mvnw verify`, with Testcontainers on the runner's Docker) on every push and pull request, uploads the test reports if anything fails, then builds the Docker image to prove it still builds.

## 2026-12-06: OpenAPI docs with their own security rules
springdoc generates the OpenAPI 3 document from the controllers and serves Swagger UI. A separate, higher-priority `SecurityFilterChain` covers only the docs URLs: it makes them public and allows the inline styles Swagger UI needs, while the rest of the site keeps the strict policy. The spec declares a bearer JWT scheme so the Authorize button works.
