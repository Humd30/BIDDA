package com.bidda.auction.auction.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;

import jakarta.persistence.LockModeType;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    List<Auction> findAllByIdIn(Collection<Long> ids);

    @Query("select distinct a.city from Auction a where a.status in :statuses and a.city <> '' order by a.city")
    List<String> findCities(@Param("statuses") Collection<AuctionStatus> statuses);

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    Optional<Auction> findWithUsersById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a where a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    Page<Auction> findBySellerId(Long sellerId, Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    Page<Auction> findBySellerIdAndStatus(Long sellerId, AuctionStatus status, Pageable pageable);

    @Query("select a.status as status, count(a) as total from Auction a where a.seller.id = :sellerId group by a.status")
    List<StatusCount> countByStatusForSeller(@Param("sellerId") Long sellerId);

    @Query("""
            select coalesce(sum(a.currentPrice), 0) from Auction a
            where a.seller.id = :sellerId and a.status = :status and a.bidCount > 0
            """)
    BigDecimal sumFinalPrices(@Param("sellerId") Long sellerId, @Param("status") AuctionStatus status);

    @Modifying
    @Query("update Auction a set a.status = :to where a.status = :from and a.startsAt <= :now")
    int updateStatusWhereStarted(@Param("from") AuctionStatus from, @Param("to") AuctionStatus to,
            @Param("now") Instant now);

    @Query("select a.id from Auction a where a.status in :statuses and a.endsAt <= :now")
    List<Long> findIdsDueToEnd(@Param("statuses") Collection<AuctionStatus> statuses, @Param("now") Instant now);

    @EntityGraph(attributePaths = {"seller", "highestBidder"})
    @Query(value = """
            select a from Auction a
            where exists (select b.id from Bid b where b.auction = a and b.bidder.id = :bidderId)
            """,
            countQuery = """
            select count(a) from Auction a
            where exists (select b.id from Bid b where b.auction = a and b.bidder.id = :bidderId)
            """)
    Page<Auction> findAuctionsBidOnBy(@Param("bidderId") Long bidderId, Pageable pageable);

    interface StatusCount {
        AuctionStatus getStatus();

        Long getTotal();
    }
}
