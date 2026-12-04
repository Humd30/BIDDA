package com.bidda.auction.auction.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;

import jakarta.persistence.LockModeType;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    Page<Auction> findByStatus(AuctionStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    Page<Auction> findByStatusAndTitleContainingIgnoreCase(AuctionStatus status, String title, Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    Optional<Auction> findWithUsersById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a where a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);
}
