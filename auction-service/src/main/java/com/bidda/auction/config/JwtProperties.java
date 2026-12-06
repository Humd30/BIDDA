package com.bidda.auction.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Validated
@ConfigurationProperties(prefix = "bidda.jwt")
public record JwtProperties(@NotBlank @Size(min = 32) String secret, @NotNull Duration ttl) {
}
