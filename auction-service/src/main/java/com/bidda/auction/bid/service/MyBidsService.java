package com.bidda.auction.bid.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.auction.service.AuctionResponseMapper;
import com.bidda.auction.bid.dto.MyBidResponse;
import com.bidda.auction.bid.dto.MyBidState;
import com.bidda.auction.bid.repository.BidRepository;
import com.bidda.auction.bid.repository.MaxBid;
import com.bidda.auction.common.PageResponse;
import com.bidda.auction.common.Pages;

@Service
public class MyBidsService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final AuctionResponseMapper mapper;

    public MyBidsService(AuctionRepository auctionRepository, BidRepository bidRepository,
            AuctionResponseMapper mapper) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<MyBidResponse> myBids(long userId, int page, int size) {
        Page<Auction> auctions = auctionRepository.findAuctionsBidOnBy(userId,
                Pages.of(page, size, Sort.by("endsAt").descending()));
        List<Auction> content = auctions.getContent();
        if (content.isEmpty()) {
            return PageResponse.of(auctions, List.of());
        }

        List<Long> ids = content.stream().map(Auction::getId).toList();
        Map<Long, MaxBid> maxBids = bidRepository.findMaxBids(userId, ids).stream()
                .collect(Collectors.toMap(MaxBid::auctionId, maxBid -> maxBid));
        List<AuctionResponse> responses = mapper.toResponses(content);

        List<MyBidResponse> result = new ArrayList<>();
        for (int i = 0; i < content.size(); i++) {
            Auction auction = content.get(i);
            MaxBid mine = maxBids.get(auction.getId());
            result.add(new MyBidResponse(responses.get(i), mine == null ? null : mine.amount(),
                    stateFor(auction, userId)));
        }
        return PageResponse.of(auctions, result);
    }

    private static MyBidState stateFor(Auction auction, long userId) {
        boolean leading = auction.getHighestBidder() != null && auction.getHighestBidder().getId().equals(userId);
        if (auction.getStatus() == AuctionStatus.ENDED) {
            return leading ? MyBidState.WON : MyBidState.LOST;
        }
        return leading ? MyBidState.WINNING : MyBidState.OUTBID;
    }
}
