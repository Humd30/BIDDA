package com.bidda.auction.auction.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;

public record AuctionResponse(
        Long id,
        String title,
        String description,
        String sellerUsername,
        BigDecimal startingPrice,
        BigDecimal minIncrement,
        BigDecimal currentPrice,
        BigDecimal nextMinimumBid,
        String highestBidderUsername,
        int bidCount,
        AuctionStatus status,
        Instant createdAt,
        Instant endsAt) {

    public static AuctionResponse from(Auction auction) {
        return new AuctionResponse(
                auction.getId(),
                auction.getTitle(),
                auction.getDescription(),
                auction.getSeller().getUsername(),
                auction.getStartingPrice(),
                auction.getMinIncrement(),
                auction.getCurrentPrice(),
                auction.nextMinimumBid(),
                auction.getHighestBidder() == null ? null : auction.getHighestBidder().getUsername(),
                auction.getBidCount(),
                auction.getStatus(),
                auction.getCreatedAt(),
                auction.getEndsAt());
    }
}
