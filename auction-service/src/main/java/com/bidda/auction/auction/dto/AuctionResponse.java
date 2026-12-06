package com.bidda.auction.auction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.common.Usernames;

public record AuctionResponse(
        Long id,
        String title,
        String description,
        Category category,
        ItemCondition condition,
        String city,
        String sellerUsername,
        BigDecimal startingPrice,
        BigDecimal minIncrement,
        BigDecimal currentPrice,
        BigDecimal nextMinimumBid,
        String highestBidder,
        int bidCount,
        AuctionStatus status,
        Instant createdAt,
        Instant startsAt,
        Instant endsAt,
        List<String> photoUrls,
        List<PhotoView> photos) {

    public static AuctionResponse from(Auction auction, List<PhotoView> photos) {
        return new AuctionResponse(
                auction.getId(),
                auction.getTitle(),
                auction.getDescription(),
                auction.getCategory(),
                auction.getCondition(),
                auction.getCity(),
                auction.getSeller().getUsername(),
                auction.getStartingPrice(),
                auction.getMinIncrement(),
                auction.getCurrentPrice(),
                auction.nextMinimumBid(),
                auction.getHighestBidder() == null ? null : Usernames.mask(auction.getHighestBidder().getUsername()),
                auction.getBidCount(),
                auction.getStatus(),
                auction.getCreatedAt(),
                auction.getStartsAt(),
                auction.getEndsAt(),
                photos.stream().map(PhotoView::url).toList(),
                photos);
    }
}
