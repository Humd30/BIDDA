package com.bidda.auction.auction.dto;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAuctionRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String description,
        @NotNull @DecimalMin("1.00") @Digits(integer = 10, fraction = 2) BigDecimal startingPrice,
        @NotNull @DecimalMin("1.00") @Digits(integer = 10, fraction = 2) BigDecimal minIncrement,
        @NotNull @Future Instant endsAt) {
}
