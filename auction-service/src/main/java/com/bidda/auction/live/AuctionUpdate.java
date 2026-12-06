package com.bidda.auction.live;

import java.math.BigDecimal;
import java.time.Instant;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.bid.dto.BidResponse;
import com.bidda.auction.common.Usernames;

public record AuctionUpdate(
        AuctionUpdateType type,
        Long auctionId,
        AuctionStatus status,
        BigDecimal currentPrice,
        BigDecimal nextMinimumBid,
        String highestBidder,
        int bidCount,
        Instant endsAt,
        BidResponse bid,
        Instant sentAt) {

    public static AuctionUpdate of(AuctionUpdateType type, Auction auction, BidResponse bid) {
        return new AuctionUpdate(
                type,
                auction.getId(),
                auction.getStatus(),
                auction.getCurrentPrice(),
                auction.nextMinimumBid(),
                auction.getHighestBidder() == null ? null : Usernames.mask(auction.getHighestBidder().getUsername()),
                auction.getBidCount(),
                auction.getEndsAt(),
                bid,
                Instant.now());
    }

    public String topic() {
        return "/topic/auctions/" + auctionId;
    }
}
