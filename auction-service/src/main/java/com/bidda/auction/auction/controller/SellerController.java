package com.bidda.auction.auction.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.dto.SellerSummaryResponse;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.service.SellerService;
import com.bidda.auction.common.PageResponse;

@RestController
@RequestMapping("/api/v1/me/selling")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping("/auctions")
    public PageResponse<AuctionResponse> myAuctions(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) AuctionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return sellerService.myAuctions(Long.parseLong(jwt.getSubject()), status, page, size);
    }

    @GetMapping("/summary")
    public SellerSummaryResponse summary(@AuthenticationPrincipal Jwt jwt) {
        return sellerService.summary(Long.parseLong(jwt.getSubject()));
    }
}
