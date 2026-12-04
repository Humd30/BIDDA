package com.bidda.auction.bid.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record PlaceBidRequest(@NotNull @DecimalMin("1.00") @Digits(integer = 10, fraction = 2) BigDecimal amount) {
}
