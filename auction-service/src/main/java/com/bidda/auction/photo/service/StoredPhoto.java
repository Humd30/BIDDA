package com.bidda.auction.photo.service;

import org.springframework.core.io.Resource;

public record StoredPhoto(Resource resource, String contentType) {
}
