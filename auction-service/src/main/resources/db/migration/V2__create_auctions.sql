CREATE TABLE auctions (
    id                BIGSERIAL     PRIMARY KEY,
    seller_id         BIGINT        NOT NULL REFERENCES users (id),
    title             VARCHAR(200)  NOT NULL,
    description       VARCHAR(5000) NOT NULL DEFAULT '',
    starting_price    NUMERIC(12,2) NOT NULL CHECK (starting_price > 0),
    min_increment     NUMERIC(12,2) NOT NULL CHECK (min_increment > 0),
    current_price     NUMERIC(12,2),
    highest_bidder_id BIGINT        REFERENCES users (id),
    bid_count         INTEGER       NOT NULL DEFAULT 0,
    status            VARCHAR(20)   NOT NULL,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ends_at           TIMESTAMPTZ   NOT NULL,
    CHECK (ends_at > created_at)
);

CREATE INDEX idx_auctions_status_ends_at ON auctions (status, ends_at);
CREATE INDEX idx_auctions_seller_id ON auctions (seller_id);
