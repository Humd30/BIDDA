package com.bidda.auction.auction.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.bidda.auction.auction.dto.AuctionResponse;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.photo.entity.AuctionPhoto;
import com.bidda.auction.photo.repository.AuctionPhotoRepository;
import com.bidda.auction.photo.repository.PhotoRef;

@Component
public class AuctionResponseMapper {

    private final AuctionPhotoRepository photoRepository;

    public AuctionResponseMapper(AuctionPhotoRepository photoRepository) {
        this.photoRepository = photoRepository;
    }

    public AuctionResponse toResponse(Auction auction) {
        return toResponses(List.of(auction)).get(0);
    }

    public List<AuctionResponse> toResponses(List<Auction> auctions) {
        if (auctions.isEmpty()) {
            return List.of();
        }
        List<Long> ids = auctions.stream().map(Auction::getId).toList();
        Map<Long, List<String>> urlsByAuction = photoRepository.findRefsByAuctionIds(ids).stream()
                .collect(Collectors.groupingBy(PhotoRef::auctionId,
                        Collectors.mapping(ref -> AuctionPhoto.urlFor(ref.fileName()), Collectors.toList())));
        return auctions.stream()
                .map(auction -> AuctionResponse.from(auction, urlsByAuction.getOrDefault(auction.getId(), List.of())))
                .toList();
    }
}
