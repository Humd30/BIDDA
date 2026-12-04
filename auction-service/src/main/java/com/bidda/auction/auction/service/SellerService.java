package com.bidda.auction.auction.service;

import java.util.EnumMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.dto.SellerSummaryResponse;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.common.PageResponse;
import com.bidda.auction.common.Pages;

@Service
public class SellerService {

    private final AuctionRepository auctionRepository;
    private final AuctionResponseMapper mapper;

    public SellerService(AuctionRepository auctionRepository, AuctionResponseMapper mapper) {
        this.auctionRepository = auctionRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<AuctionResponse> myAuctions(long sellerId, AuctionStatus status, int page, int size) {
        var pageable = Pages.of(page, size, Sort.by("createdAt").descending());
        Page<Auction> auctions = status == null
                ? auctionRepository.findBySellerId(sellerId, pageable)
                : auctionRepository.findBySellerIdAndStatus(sellerId, status, pageable);
        return PageResponse.of(auctions, mapper.toResponses(auctions.getContent()));
    }

    @Transactional(readOnly = true)
    public SellerSummaryResponse summary(long sellerId) {
        Map<AuctionStatus, Long> counts = new EnumMap<>(AuctionStatus.class);
        for (AuctionRepository.StatusCount row : auctionRepository.countByStatusForSeller(sellerId)) {
            counts.put(row.getStatus(), row.getTotal());
        }
        return new SellerSummaryResponse(
                counts.getOrDefault(AuctionStatus.DRAFT, 0L),
                counts.getOrDefault(AuctionStatus.SCHEDULED, 0L),
                counts.getOrDefault(AuctionStatus.ACTIVE, 0L),
                counts.getOrDefault(AuctionStatus.ENDED, 0L),
                counts.getOrDefault(AuctionStatus.CANCELLED, 0L),
                auctionRepository.sumFinalPrices(sellerId, AuctionStatus.ENDED));
    }
}
