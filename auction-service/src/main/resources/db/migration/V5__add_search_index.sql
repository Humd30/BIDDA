ALTER TABLE auctions ADD COLUMN search_vector tsvector GENERATED ALWAYS AS (
    setweight(to_tsvector('english', coalesce(title, '')), 'A') ||
    setweight(to_tsvector('english', coalesce(description, '')), 'B')
) STORED;

CREATE INDEX idx_auctions_search_vector ON auctions USING GIN (search_vector);
CREATE INDEX idx_auctions_category_status ON auctions (category, status);
