package com.bidda.auction.auction.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.dto.CreateAuctionRequest;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.common.ApiException;
import com.bidda.auction.common.PageResponse;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@Service
public class AuctionService {

    private static final Duration MIN_DURATION = Duration.ofMinutes(1);
    private static final Duration MAX_DURATION = Duration.ofDays(30);
    private static final int MAX_PAGE_SIZE = 100;

    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;

    public AuctionService(AuctionRepository auctionRepository, UserRepository userRepository) {
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AuctionResponse create(long sellerId, CreateAuctionRequest request) {
        Instant now = Instant.now();
        Instant startsAt = request.startsAt() == null || request.startsAt().isBefore(now) ? now : request.startsAt();
        if (startsAt.isAfter(now.plus(MAX_DURATION))) {
            throw ApiException.badRequest("Auction can start at most 30 days from now");
        }
        if (request.endsAt().isBefore(startsAt.plus(MIN_DURATION))) {
            throw ApiException.badRequest("Auction must run for at least 1 minute");
        }
        if (request.endsAt().isAfter(startsAt.plus(MAX_DURATION))) {
            throw ApiException.badRequest("Auction can run for at most 30 days");
        }
        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Auction auction = new Auction(seller, request.title().trim(), request.description(), request.category(),
                request.condition(), request.city().trim(), request.startingPrice(), request.minIncrement(),
                startsAt, request.endsAt(), now);
        return AuctionResponse.from(auctionRepository.save(auction));
    }

    @Transactional(readOnly = true)
    public AuctionResponse get(long id) {
        return AuctionResponse.from(findAuction(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuctionResponse> list(AuctionStatus status, String query, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("endsAt").ascending());
        var auctions = (query == null || query.isBlank())
                ? auctionRepository.findByStatus(status, pageable)
                : auctionRepository.findByStatusAndTitleContainingIgnoreCase(status, query.trim(), pageable);
        return PageResponse.from(auctions.map(AuctionResponse::from));
    }

    @Transactional
    public AuctionResponse cancel(long id, long requesterId) {
        Auction auction = findAuction(id);
        auction.cancel(requesterId);
        return AuctionResponse.from(auction);
    }

    private Auction findAuction(long id) {
        return auctionRepository.findWithUsersById(id)
                .orElseThrow(() -> ApiException.notFound("Auction " + id + " not found"));
    }
}
