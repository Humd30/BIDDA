package com.bidda.auction.bid.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bidda.auction.bid.dto.MyBidResponse;
import com.bidda.auction.bid.service.MyBidsService;
import com.bidda.auction.common.PageResponse;

@RestController
public class MyBidsController {

    private final MyBidsService myBidsService;

    public MyBidsController(MyBidsService myBidsService) {
        this.myBidsService = myBidsService;
    }

    @GetMapping("/api/v1/me/bids")
    public PageResponse<MyBidResponse> myBids(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return myBidsService.myBids(Long.parseLong(jwt.getSubject()), page, size);
    }
}
