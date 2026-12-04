package com.bidda.auction.bid.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.bidda.auction.bid.entity.Bid;
import com.bidda.auction.common.Usernames;

public record BidResponse(Long id, Long auctionId, String bidder, BigDecimal amount, Instant placedAt) {

    public static BidResponse from(Bid bid) {
        return new BidResponse(bid.getId(), bid.getAuction().getId(), Usernames.mask(bid.getBidder().getUsername()),
                bid.getAmount(), bid.getPlacedAt());
    }
}
