package com.bidda.auction.photo.dto;

import com.bidda.auction.photo.entity.AuctionPhoto;

public record PhotoResponse(Long id, String url, String contentType, long sizeBytes) {

    public static PhotoResponse from(AuctionPhoto photo) {
        return new PhotoResponse(photo.getId(), AuctionPhoto.urlFor(photo.getFileName()), photo.getContentType(),
                photo.getSizeBytes());
    }
}
