package com.bidda.auction.auction.dto;

import java.util.List;

import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.search.SearchSort;

public record SearchFiltersResponse(List<Category> categories, List<ItemCondition> conditions,
        List<SearchSort> sorts, List<String> cities) {
}
