# Bidda

[![CI](https://github.com/Humd30/BIDDA/actions/workflows/ci.yml/badge.svg)](https://github.com/Humd30/BIDDA/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-336791)

An online auction platform for India. Sellers list items with photos and a schedule, buyers search and filter listings, and everyone watching an auction sees new bids the moment they are placed. Bidding stays correct even when many people bid at the same instant.

![Home page with search, filters and live auctions](docs/images/home.png)

## Features

**For buyers**
- Full-text search with stemming and exact phrases ("bikes" finds "bike", `"red apple"` matches only that phrase), ranked by relevance
- Filters for category, condition, city, price range and status, with six sort orders; filters live in the URL so searches can be shared
- Live auction page: price, countdown and bid history update in real time over WebSockets
- "You've been outbid" and "You won" notices, plus a My bids page with Winning / Outbid / Won / Lost
- Anti-sniping: a bid in the last 2 minutes extends the auction by 2 minutes

**For sellers**
- One-form listing flow: details, 3 to 10 photos with drag-and-drop previews, start now or schedule for later
- Selling dashboard with live, upcoming, draft and ended counts, total sales, and cancel for listings without bids

![Auction page with live bidding](docs/images/auction.png)

| Selling dashboard | Sell an item |
|---|---|
| ![Selling dashboard](docs/images/selling.png) | ![Sell form](docs/images/sell.png) |

## How bidding stays correct

Two people can click "Place bid" for the same amount at the same millisecond. Bidda handles this in the database, not in application memory:

1. `BidService` loads the auction with `SELECT ... FOR UPDATE`, which locks that one row.
2. With the lock held it checks the rules (auction open, amount at least current price plus the minimum raise, bidder is not the seller or the current leader), updates the price and inserts the bid.
3. The transaction commits and releases the lock. A second bid that was waiting now sees the new price and is rejected if it is no longer high enough.

A `UNIQUE (auction_id, amount)` constraint is a second safety net. `BidConcurrencyTest` fires 20 bids at the same instant and checks that exactly one wins and that the stored price, bid count and bid rows always agree. Live updates are sent only after the transaction commits, so no one ever sees a bid that was rolled back.

## Architecture

```mermaid
flowchart LR
    Browser["Browser<br/>HTML + JS pages"] -- "REST /api/v1 (JWT)" --> API
    Browser <-- "STOMP over WebSocket /ws" --> Broker

    subgraph App["auction-service (Spring Boot)"]
        API["Controllers"] --> Services["Services<br/>auth, auctions, bids, photos, search"]
        Services --> Events["AuctionUpdate events<br/>(after commit)"]
        Events --> Broker["Message broker<br/>/topic/auctions/{id}"]
        Job["Lifecycle job<br/>every 5 s"] --> Services
    end

    Services --> DB[("PostgreSQL<br/>Flyway migrations,<br/>full-text index")]
    Services --> Disk[("Photo storage")]
```

## Tech stack

| Area | Choice |
|---|---|
| Language / framework | Java 21, Spring Boot 3.5 (Web MVC, Data JPA, Security, WebSocket, Validation, Actuator) |
| Database | PostgreSQL 17, schema managed by Flyway, full-text search with a GIN index |
| Auth | Stateless JWT (HS256) via Spring Security's OAuth2 resource server, BCrypt password hashes |
| Real time | STOMP over WebSocket, broadcast after commit with `@TransactionalEventListener` |
| Frontend | Plain HTML, CSS and JavaScript served by Spring, no build step, strict Content-Security-Policy |
| Tests | JUnit 5, MockMvc, Testcontainers (real PostgreSQL), a real WebSocket client, a 20-thread concurrency test |
| Delivery | Multi-stage Dockerfile (layered jar, non-root), Docker Compose, GitHub Actions CI |
| API docs | OpenAPI 3 with Swagger UI |

## Running it

**With Docker (whole stack, one command)**

```bash
cp .env.example .env        # then set POSTGRES_PASSWORD and BIDDA_JWT_SECRET (32+ characters)
docker compose up -d --build
```

Open http://localhost:8080. Set `BIDDA_PROFILE=demo` in `.env` to load sample listings on first start.

**For development** (needs JDK 21 and Docker running)

```bash
cd auction-service
./mvnw spring-boot:run                                    # starts PostgreSQL automatically via Docker Compose
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo    # same, with sample data
./mvnw verify                                             # all tests (uses Testcontainers)
```

The demo profile creates `demo_seller`, `demo_buyer` and `demo_rival` (password `demo12345`) and nine listings, one of which ends a few minutes after startup. Open the same auction in two browser windows logged in as different buyers to watch live bidding and anti-sniping.

## API

Interactive docs are at **http://localhost:8080/swagger-ui.html**. Log in with `POST /api/v1/auth/login`, click **Authorize** and paste the `accessToken`.

| Method | Endpoint | What it does |
|---|---|---|
| POST | `/api/v1/auth/register`, `/api/v1/auth/login` | Create an account, get a JWT |
| GET | `/api/v1/auctions?q=&category=&condition=&city=&minPrice=&maxPrice=&status=&sort=` | Search and filter |
| GET | `/api/v1/auctions/{id}`, `/api/v1/auctions/{id}/bids` | Listing details and bid history |
| POST | `/api/v1/auctions` | Create a draft listing |
| POST | `/api/v1/auctions/{id}/photos` | Upload a photo (JPEG, PNG or WebP, up to 5 MB, max 10) |
| POST | `/api/v1/auctions/{id}/publish`, `/api/v1/auctions/{id}/cancel` | Publish (needs 3+ photos) or cancel |
| POST | `/api/v1/auctions/{id}/bids` | Place a bid |
| GET | `/api/v1/me/bids`, `/api/v1/me/selling/summary`, `/api/v1/me/selling/auctions` | Buyer and seller dashboards |
| WS | `/ws`, subscribe to `/topic/auctions/{id}` | Live bid, cancel and end events |

Errors use RFC 9457 problem details, for example `{"status": 409, "detail": "Bid must be at least 154000"}`.

## Project structure

```
auction-service/
  src/main/java/com/bidda/auction/
    auction/    listings, search, seller dashboard, lifecycle job
    bid/        bidding, bid history, my bids
    photo/      upload, validation by file signature, storage, serving
    user/       registration, login, JWT
    live/       WebSocket update events
    config/     security, WebSocket, OpenAPI, scheduling
    demo/       optional sample data (demo profile)
  src/main/resources/
    db/migration/   Flyway migrations V1 to V5
    static/         web pages, CSS and JavaScript
  src/test/java/    integration, concurrency, WebSocket and security tests
core-java-prototype/  the console version the project started from
docs/                 roadmap, progress log and design decisions
```

## Design decisions

Every significant choice, with the reasoning and the alternatives considered, is written down in [docs/decisions.md](docs/decisions.md): row locking versus optimistic locking, PostgreSQL full-text search versus a search engine, how photos are validated and stored, why live updates wait for the commit, and more.

## What's next

- Move photos to object storage (S3-compatible) so several app instances can share them
- Use a shared message broker (RabbitMQ or Redis) for WebSocket updates across instances
- Email or push notifications when a user is outbid or wins
- An AI assistant that drafts listing descriptions from a few details
