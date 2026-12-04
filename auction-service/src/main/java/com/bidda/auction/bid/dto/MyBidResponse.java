package com.bidda.auction.bid.dto;

import java.math.BigDecimal;

import com.bidda.auction.auction.dto.AuctionResponse;

public record MyBidResponse(AuctionResponse auction, BigDecimal myHighestBid, MyBidState state) {
}
