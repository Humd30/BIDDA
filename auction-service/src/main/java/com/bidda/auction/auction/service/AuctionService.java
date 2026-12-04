package com.bidda.auction.auction.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.data.domain.Page;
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
import com.bidda.auction.common.Pages;
import com.bidda.auction.photo.repository.AuctionPhotoRepository;
import com.bidda.auction.photo.service.PhotoService;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@Service
public class AuctionService {

    private static final Duration MIN_DURATION = Duration.ofMinutes(1);
    private static final Duration MAX_DURATION = Duration.ofDays(30);

    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;
    private final AuctionPhotoRepository photoRepository;
    private final AuctionResponseMapper mapper;

    public AuctionService(AuctionRepository auctionRepository, UserRepository userRepository,
            AuctionPhotoRepository photoRepository, AuctionResponseMapper mapper) {
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
        this.photoRepository = photoRepository;
        this.mapper = mapper;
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
        return mapper.toResponse(auctionRepository.save(auction));
    }

    @Transactional
    public AuctionResponse publish(long id, long sellerId) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Auction " + id + " not found"));
        auction.publish(sellerId, photoRepository.countByAuctionId(id), PhotoService.MIN_PHOTOS, Instant.now());
        return mapper.toResponse(auction);
    }

    @Transactional(readOnly = true)
    public AuctionResponse get(long id, Long viewerId) {
        Auction auction = auctionRepository.findWithUsersById(id)
                .filter(found -> found.isVisibleTo(viewerId))
                .orElseThrow(() -> ApiException.notFound("Auction " + id + " not found"));
        return mapper.toResponse(auction);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuctionResponse> list(AuctionStatus status, String query, int page, int size) {
        if (status == AuctionStatus.DRAFT) {
            throw ApiException.badRequest("Drafts are not listed publicly");
        }
        var pageable = Pages.of(page, size, Sort.by("endsAt").ascending());
        Page<Auction> auctions = (query == null || query.isBlank())
                ? auctionRepository.findByStatus(status, pageable)
                : auctionRepository.findByStatusAndTitleContainingIgnoreCase(status, query.trim(), pageable);
        return PageResponse.of(auctions, mapper.toResponses(auctions.getContent()));
    }

    @Transactional
    public AuctionResponse cancel(long id, long requesterId) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Auction " + id + " not found"));
        auction.cancel(requesterId);
        return mapper.toResponse(auction);
    }
}
