package com.bidda.auction.bid.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PlaceBidResponse(BidResponse bid, BigDecimal currentPrice, BigDecimal nextMinimumBid, int bidCount,
        Instant endsAt) {
}
