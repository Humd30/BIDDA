package com.bidda.auction.auction.dto;

import java.math.BigDecimal;

public record SellerSummaryResponse(long drafts, long scheduled, long active, long ended, long cancelled,
        BigDecimal totalSales) {
}
