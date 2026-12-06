package com.bidda.auction.auction.search;

import java.util.List;

public record SearchResult(List<Long> ids, long total) {
}
