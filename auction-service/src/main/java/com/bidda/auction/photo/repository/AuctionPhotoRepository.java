package com.bidda.auction.photo.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bidda.auction.photo.entity.AuctionPhoto;

public interface AuctionPhotoRepository extends JpaRepository<AuctionPhoto, Long> {

    long countByAuctionId(Long auctionId);

    Optional<AuctionPhoto> findByFileName(String fileName);

    Optional<AuctionPhoto> findByIdAndAuctionId(Long id, Long auctionId);

    @Query("""
            select new com.bidda.auction.photo.repository.PhotoRef(p.auction.id, p.id, p.fileName)
            from AuctionPhoto p
            where p.auction.id in :auctionIds
            order by p.id
            """)
    List<PhotoRef> findRefsByAuctionIds(@Param("auctionIds") Collection<Long> auctionIds);
}
