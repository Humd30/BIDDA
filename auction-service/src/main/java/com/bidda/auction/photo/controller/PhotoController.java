package com.bidda.auction.photo.controller;

import java.time.Duration;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.bidda.auction.photo.dto.PhotoResponse;
import com.bidda.auction.photo.service.PhotoService;
import com.bidda.auction.photo.service.StoredPhoto;

@RestController
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @PostMapping(path = "/api/v1/auctions/{auctionId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PhotoResponse upload(@AuthenticationPrincipal Jwt jwt, @PathVariable long auctionId,
            @RequestParam("file") MultipartFile file) {
        return photoService.upload(auctionId, Long.parseLong(jwt.getSubject()), file);
    }

    @DeleteMapping("/api/v1/auctions/{auctionId}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long auctionId, @PathVariable long photoId) {
        photoService.delete(auctionId, photoId, Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/api/v1/photos/{fileName}")
    public ResponseEntity<Resource> photo(@PathVariable String fileName) {
        StoredPhoto photo = photoService.load(fileName);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(photo.resource());
    }
}
