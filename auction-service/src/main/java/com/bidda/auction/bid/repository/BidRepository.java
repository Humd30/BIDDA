package com.bidda.auction.bid.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.bidda.auction.bid.entity.Bid;

public interface BidRepository extends JpaRepository<Bid, Long> {

    @EntityGraph(attributePaths = "bidder")
    Page<Bid> findByAuctionIdOrderByAmountDesc(Long auctionId, Pageable pageable);

    long countByAuctionId(Long auctionId);
}
