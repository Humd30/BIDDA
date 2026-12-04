package com.bidda.auction.user.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
