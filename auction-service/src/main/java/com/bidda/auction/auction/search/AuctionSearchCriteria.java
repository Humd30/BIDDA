package com.bidda.auction.auction.search;

import java.math.BigDecimal;

import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;

public record AuctionSearchCriteria(
        String query,
        Category category,
        ItemCondition condition,
        String city,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        AuctionStatus status,
        SearchSort sort) {

    public boolean hasQuery() {
        return query != null && !query.isBlank();
    }

    public SearchSort effectiveSort() {
        if (sort == null || (sort == SearchSort.RELEVANCE && !hasQuery())) {
            return hasQuery() ? SearchSort.RELEVANCE : SearchSort.ENDING_SOON;
        }
        return sort;
    }
}
