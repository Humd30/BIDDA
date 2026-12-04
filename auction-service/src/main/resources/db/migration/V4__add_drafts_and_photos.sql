CREATE TABLE auction_photos (
    id           BIGSERIAL    PRIMARY KEY,
    auction_id   BIGINT       NOT NULL REFERENCES auctions (id),
    file_name    VARCHAR(100) NOT NULL UNIQUE,
    content_type VARCHAR(50)  NOT NULL,
    size_bytes   BIGINT       NOT NULL,
    uploaded_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_auction_photos_auction_id ON auction_photos (auction_id);
CREATE INDEX idx_auctions_seller_status ON auctions (seller_id, status);
