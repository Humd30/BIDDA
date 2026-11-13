package com.bidda.prototype;

import java.math.BigDecimal;
import java.time.Instant;

public record Bid(String bidderName, BigDecimal amount, Instant placedAt) {
}
