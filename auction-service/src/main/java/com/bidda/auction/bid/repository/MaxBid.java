package com.bidda.auction.bid.repository;

import java.math.BigDecimal;

public record MaxBid(Long auctionId, BigDecimal amount) {
}
