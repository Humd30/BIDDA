package com.bidda.auction.bid.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bidda.auction.bid.entity.Bid;

public interface BidRepository extends JpaRepository<Bid, Long> {

    @EntityGraph(attributePaths = "bidder")
    Page<Bid> findByAuctionIdOrderByAmountDesc(Long auctionId, Pageable pageable);

    long countByAuctionId(Long auctionId);

    @Query("""
            select new com.bidda.auction.bid.repository.MaxBid(b.auction.id, max(b.amount))
            from Bid b
            where b.bidder.id = :bidderId and b.auction.id in :auctionIds
            group by b.auction.id
            """)
    List<MaxBid> findMaxBids(@Param("bidderId") Long bidderId, @Param("auctionIds") Collection<Long> auctionIds);
}
