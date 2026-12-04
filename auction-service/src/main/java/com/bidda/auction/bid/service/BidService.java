package com.bidda.auction.bid.service;

import java.time.Instant;

import org.springframework.data.domain.PageRequest;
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
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@Service
public class BidService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final UserRepository userRepository;

    public BidService(AuctionRepository auctionRepository, BidRepository bidRepository, UserRepository userRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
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

        return new PlaceBidResponse(BidResponse.from(bid), auction.getCurrentPrice(), auction.nextMinimumBid(),
                auction.getBidCount(), auction.getEndsAt());
    }

    @Transactional(readOnly = true)
    public PageResponse<BidResponse> history(long auctionId, int page, int size) {
        if (!auctionRepository.existsById(auctionId)) {
            throw ApiException.notFound("Auction " + auctionId + " not found");
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        return PageResponse.from(bidRepository.findByAuctionIdOrderByAmountDesc(auctionId, pageable)
                .map(BidResponse::from));
    }
}
