package com.bidda.auction.auction.entity;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.http.HttpStatus;

import com.bidda.auction.common.ApiException;
import com.bidda.auction.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "auctions")
public class Auction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 5000)
    private String description;

    @Column(name = "starting_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal startingPrice;

    @Column(name = "min_increment", nullable = false, precision = 12, scale = 2)
    private BigDecimal minIncrement;

    @Column(name = "current_price", precision = 12, scale = 2)
    private BigDecimal currentPrice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_bidder_id")
    private User highestBidder;

    @Column(name = "bid_count", nullable = false)
    private int bidCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuctionStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    protected Auction() {
    }

    public Auction(User seller, String title, String description, BigDecimal startingPrice,
            BigDecimal minIncrement, Instant endsAt) {
        this.seller = seller;
        this.title = title;
        this.description = description == null ? "" : description;
        this.startingPrice = startingPrice;
        this.minIncrement = minIncrement;
        this.status = AuctionStatus.ACTIVE;
        this.createdAt = Instant.now();
        this.endsAt = endsAt;
    }

    public BigDecimal nextMinimumBid() {
        return currentPrice == null ? startingPrice : currentPrice.add(minIncrement);
    }

    public void cancel(long requesterId) {
        if (!seller.getId().equals(requesterId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the seller can cancel this auction");
        }
        if (status != AuctionStatus.ACTIVE) {
            throw ApiException.conflict("Only an active auction can be cancelled");
        }
        if (bidCount > 0) {
            throw ApiException.conflict("An auction with bids cannot be cancelled");
        }
        status = AuctionStatus.CANCELLED;
    }

    public Long getId() {
        return id;
    }

    public User getSeller() {
        return seller;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getStartingPrice() {
        return startingPrice;
    }

    public BigDecimal getMinIncrement() {
        return minIncrement;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public User getHighestBidder() {
        return highestBidder;
    }

    public int getBidCount() {
        return bidCount;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }
}
