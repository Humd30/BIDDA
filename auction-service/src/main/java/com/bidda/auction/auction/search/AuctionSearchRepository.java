package com.bidda.auction.auction.search;

import java.util.List;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuctionSearchRepository {

    private static final String PRICE = "coalesce(a.current_price, a.starting_price)";
    private static final String TS_QUERY = "websearch_to_tsquery('english', :q)";

    private final NamedParameterJdbcTemplate jdbc;

    public AuctionSearchRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public SearchResult search(AuctionSearchCriteria criteria, long offset, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource("status", criteria.status().name());
        StringBuilder where = new StringBuilder(" WHERE a.status = :status");

        if (criteria.hasQuery()) {
            String query = criteria.query().trim();
            where.append(" AND (a.search_vector @@ ").append(TS_QUERY).append(" OR a.title ILIKE :like)");
            params.addValue("q", query);
            params.addValue("like", "%" + escapeLike(query) + "%");
        }
        if (criteria.category() != null) {
            where.append(" AND a.category = :category");
            params.addValue("category", criteria.category().name());
        }
        if (criteria.condition() != null) {
            where.append(" AND a.item_condition = :condition");
            params.addValue("condition", criteria.condition().name());
        }
        if (criteria.city() != null && !criteria.city().isBlank()) {
            where.append(" AND lower(a.city) = lower(:city)");
            params.addValue("city", criteria.city().trim());
        }
        if (criteria.minPrice() != null) {
            where.append(" AND ").append(PRICE).append(" >= :minPrice");
            params.addValue("minPrice", criteria.minPrice());
        }
        if (criteria.maxPrice() != null) {
            where.append(" AND ").append(PRICE).append(" <= :maxPrice");
            params.addValue("maxPrice", criteria.maxPrice());
        }

        Long total = jdbc.queryForObject("SELECT count(*) FROM auctions a" + where, params, Long.class);

        params.addValue("limit", limit);
        params.addValue("offset", offset);
        List<Long> ids = jdbc.queryForList(
                "SELECT a.id FROM auctions a" + where + " ORDER BY " + orderBy(criteria.effectiveSort())
                        + ", a.id LIMIT :limit OFFSET :offset",
                params, Long.class);

        return new SearchResult(ids, total == null ? 0 : total);
    }

    private static String orderBy(SearchSort sort) {
        return switch (sort) {
            case RELEVANCE -> "ts_rank(a.search_vector, " + TS_QUERY + ") DESC, a.ends_at ASC";
            case ENDING_SOON -> "a.ends_at ASC";
            case NEWEST -> "a.created_at DESC";
            case PRICE_LOW -> PRICE + " ASC";
            case PRICE_HIGH -> PRICE + " DESC";
            case MOST_BIDS -> "a.bid_count DESC, a.ends_at ASC";
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
