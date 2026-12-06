package com.bidda.auction.bid.service;

import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.bid.dto.BidResponse;
import com.bidda.auction.bid.dto.PlaceBidRequest;
import com.bidda.auction.bid.dto.PlaceBidResponse;
import com.bidda.auction.bid.entity.Bid;
import com.bidda.auction.bid.repository.BidRepository;
import com.bidda.auction.common.ApiException;
import com.bidda.auction.common.PageResponse;
import com.bidda.auction.common.Pages;
import com.bidda.auction.live.AuctionUpdate;
import com.bidda.auction.live.AuctionUpdateType;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@Service
public class BidService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;

    public BidService(AuctionRepository auctionRepository, BidRepository bidRepository, UserRepository userRepository,
            ApplicationEventPublisher events) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
        this.events = events;
    }

    @Transactional
    public PlaceBidResponse placeBid(long auctionId, long bidderId, PlaceBidRequest request) {
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> ApiException.notFound("Auction " + auctionId + " not found"));
        User bidder = userRepository.findById(bidderId)
                .orElseThrow(() -> ApiException.notFound("User not found"));

        Instant now = Instant.now();
        auction.acceptBid(bidder, request.amount(), now);
        Bid bid = bidRepository.save(new Bid(auction, bidder, request.amount(), now));
        BidResponse bidResponse = BidResponse.from(bid);
        events.publishEvent(AuctionUpdate.of(AuctionUpdateType.BID_PLACED, auction, bidResponse));

        return new PlaceBidResponse(bidResponse, auction.getCurrentPrice(), auction.nextMinimumBid(),
                auction.getBidCount(), auction.getEndsAt());
    }

    @Transactional(readOnly = true)
    public PageResponse<BidResponse> history(long auctionId, int page, int size) {
        auctionRepository.findById(auctionId)
                .filter(auction -> auction.isVisibleTo(null))
                .orElseThrow(() -> ApiException.notFound("Auction " + auctionId + " not found"));
        var pageable = Pages.of(page, size, Sort.unsorted());
        return PageResponse.from(bidRepository.findByAuctionIdOrderByAmountDesc(auctionId, pageable)
                .map(BidResponse::from));
    }
}
