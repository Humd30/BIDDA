package com.bidda.auction.auction.controller;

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

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.dto.CreateAuctionRequest;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.service.AuctionService;
import com.bidda.auction.common.PageResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auctions")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateAuctionRequest request) {
        return auctionService.create(Long.parseLong(jwt.getSubject()), request);
    }

    @GetMapping
    public PageResponse<AuctionResponse> list(
            @RequestParam(defaultValue = "ACTIVE") AuctionStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return auctionService.list(status, q, page, size);
    }

    @GetMapping("/{id}")
    public AuctionResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return auctionService.get(id, jwt == null ? null : Long.parseLong(jwt.getSubject()));
    }

    @PostMapping("/{id}/publish")
    public AuctionResponse publish(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return auctionService.publish(id, Long.parseLong(jwt.getSubject()));
    }

    @PostMapping("/{id}/cancel")
    public AuctionResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return auctionService.cancel(id, Long.parseLong(jwt.getSubject()));
    }
}
