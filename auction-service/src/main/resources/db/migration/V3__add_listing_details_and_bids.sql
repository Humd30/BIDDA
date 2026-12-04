ALTER TABLE auctions
    ADD COLUMN category       VARCHAR(30)  NOT NULL DEFAULT 'OTHER',
    ADD COLUMN item_condition VARCHAR(20)  NOT NULL DEFAULT 'USED',
    ADD COLUMN city           VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN starts_at      TIMESTAMPTZ;

UPDATE auctions SET starts_at = created_at WHERE starts_at IS NULL;

ALTER TABLE auctions
    ALTER COLUMN starts_at SET NOT NULL,
    ADD CONSTRAINT auctions_ends_after_start CHECK (ends_at > starts_at);

CREATE TABLE bids (
    id         BIGSERIAL     PRIMARY KEY,
    auction_id BIGINT        NOT NULL REFERENCES auctions (id),
    bidder_id  BIGINT        NOT NULL REFERENCES users (id),
    amount     NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    placed_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT bids_auction_amount_unique UNIQUE (auction_id, amount)
);

CREATE INDEX idx_bids_bidder_placed_at ON bids (bidder_id, placed_at DESC);
