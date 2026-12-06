package com.bidda.auction.auction.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.dto.CreateAuctionRequest;
import com.bidda.auction.auction.dto.SearchFiltersResponse;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.auction.search.AuctionSearchCriteria;
import com.bidda.auction.auction.search.AuctionSearchRepository;
import com.bidda.auction.auction.search.SearchResult;
import com.bidda.auction.auction.search.SearchSort;
import com.bidda.auction.common.ApiException;
import com.bidda.auction.common.PageResponse;
import com.bidda.auction.common.Pages;
import com.bidda.auction.live.AuctionUpdate;
import com.bidda.auction.live.AuctionUpdateType;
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
    private final AuctionSearchRepository searchRepository;
    private final ApplicationEventPublisher events;

    public AuctionService(AuctionRepository auctionRepository, UserRepository userRepository,
            AuctionPhotoRepository photoRepository, AuctionResponseMapper mapper,
            AuctionSearchRepository searchRepository, ApplicationEventPublisher events) {
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
        this.photoRepository = photoRepository;
        this.mapper = mapper;
        this.searchRepository = searchRepository;
        this.events = events;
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
    public PageResponse<AuctionResponse> search(AuctionSearchCriteria criteria, int page, int size) {
        if (criteria.status() == AuctionStatus.DRAFT || criteria.status() == AuctionStatus.CANCELLED) {
            throw ApiException.badRequest("Only scheduled, active or ended auctions can be searched");
        }
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw ApiException.badRequest("minPrice cannot be greater than maxPrice");
        }
        Pageable pageable = Pages.of(page, size, Sort.unsorted());
        SearchResult result = searchRepository.search(criteria, pageable.getOffset(), pageable.getPageSize());

        Map<Long, Auction> byId = auctionRepository.findAllByIdIn(result.ids()).stream()
                .collect(Collectors.toMap(Auction::getId, Function.identity()));
        List<Auction> ordered = result.ids().stream().map(byId::get).filter(auction -> auction != null).toList();

        return PageResponse.of(new PageImpl<>(ordered, pageable, result.total()), mapper.toResponses(ordered));
    }

    @Transactional(readOnly = true)
    public SearchFiltersResponse filters() {
        return new SearchFiltersResponse(
                Arrays.asList(Category.values()),
                Arrays.asList(ItemCondition.values()),
                Arrays.asList(SearchSort.values()),
                auctionRepository.findCities(List.of(AuctionStatus.SCHEDULED, AuctionStatus.ACTIVE)));
    }

    @Transactional
    public AuctionResponse cancel(long id, long requesterId) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Auction " + id + " not found"));
        auction.cancel(requesterId);
        events.publishEvent(AuctionUpdate.of(AuctionUpdateType.AUCTION_CANCELLED, auction, null));
        return mapper.toResponse(auction);
    }
}
