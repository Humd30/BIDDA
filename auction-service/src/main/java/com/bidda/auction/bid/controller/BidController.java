package com.bidda.auction.bid.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.bidda.auction.bid.dto.BidResponse;
import com.bidda.auction.bid.dto.PlaceBidRequest;
import com.bidda.auction.bid.dto.PlaceBidResponse;
import com.bidda.auction.bid.service.BidService;
import com.bidda.auction.common.PageResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auctions/{auctionId}/bids")
public class BidController {

    private final BidService bidService;

    public BidController(BidService bidService) {
        this.bidService = bidService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlaceBidResponse placeBid(@AuthenticationPrincipal Jwt jwt, @PathVariable long auctionId,
            @Valid @RequestBody PlaceBidRequest request) {
        return bidService.placeBid(auctionId, Long.parseLong(jwt.getSubject()), request);
    }

    @GetMapping
    public PageResponse<BidResponse> history(@PathVariable long auctionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return bidService.history(auctionId, page, size);
    }
}
