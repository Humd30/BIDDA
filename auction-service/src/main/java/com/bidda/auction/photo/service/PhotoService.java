package com.bidda.auction.photo.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.regex.Pattern;

import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.common.ApiException;
import com.bidda.auction.photo.dto.PhotoResponse;
import com.bidda.auction.photo.entity.AuctionPhoto;
import com.bidda.auction.photo.repository.AuctionPhotoRepository;

@Service
public class PhotoService {

    public static final int MIN_PHOTOS = 3;
    public static final int MAX_PHOTOS = 10;

    private static final Pattern FILE_NAME = Pattern.compile("^[0-9a-f-]{36}\\.(jpg|png|webp)$");

    private final AuctionRepository auctionRepository;
    private final AuctionPhotoRepository photoRepository;
    private final PhotoStorage storage;

    public PhotoService(AuctionRepository auctionRepository, AuctionPhotoRepository photoRepository,
            PhotoStorage storage) {
        this.auctionRepository = auctionRepository;
        this.photoRepository = photoRepository;
        this.storage = storage;
    }

    @Transactional
    public PhotoResponse upload(long auctionId, long sellerId, MultipartFile file) {
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> ApiException.notFound("Auction " + auctionId + " not found"));
        auction.requireEditableDraft(sellerId);
        if (photoRepository.countByAuctionId(auctionId) >= MAX_PHOTOS) {
            throw ApiException.conflict("A listing can have at most " + MAX_PHOTOS + " photos");
        }

        byte[] bytes = readBytes(file);
        ImageType type = ImageType.detect(bytes)
                .orElseThrow(() -> ApiException.badRequest("Only JPEG, PNG or WebP images are allowed"));
        String fileName = storage.store(bytes, type.extension());
        AuctionPhoto photo = photoRepository.save(
                new AuctionPhoto(auction, fileName, type.contentType(), bytes.length, Instant.now()));
        return PhotoResponse.from(photo);
    }

    @Transactional
    public void delete(long auctionId, long photoId, long sellerId) {
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> ApiException.notFound("Auction " + auctionId + " not found"));
        auction.requireEditableDraft(sellerId);
        AuctionPhoto photo = photoRepository.findByIdAndAuctionId(photoId, auctionId)
                .orElseThrow(() -> ApiException.notFound("Photo not found"));
        photoRepository.delete(photo);
        storage.delete(photo.getFileName());
    }

    @Transactional(readOnly = true)
    public StoredPhoto load(String fileName) {
        if (!FILE_NAME.matcher(fileName).matches()) {
            throw ApiException.notFound("Photo not found");
        }
        AuctionPhoto photo = photoRepository.findByFileName(fileName)
                .orElseThrow(() -> ApiException.notFound("Photo not found"));
        FileSystemResource resource = new FileSystemResource(storage.resolve(fileName));
        if (!resource.exists()) {
            throw ApiException.notFound("Photo not found");
        }
        return new StoredPhoto(resource, photo.getContentType());
    }

    private static byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Photo file is empty");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded photo", e);
        }
    }
}
