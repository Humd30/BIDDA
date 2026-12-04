package com.bidda.auction.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bidda.jwt")
public record JwtProperties(String secret, Duration ttl) {
}
