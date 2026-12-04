package com.bidda.auction.auction.entity;

import java.math.BigDecimal;
import java.time.Duration;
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

    public static final Duration ANTI_SNIPING_WINDOW = Duration.ofMinutes(2);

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_condition", nullable = false, length = 20)
    private ItemCondition condition;

    @Column(nullable = false, length = 100)
    private String city;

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

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    protected Auction() {
    }

    public Auction(User seller, String title, String description, Category category, ItemCondition condition,
            String city, BigDecimal startingPrice, BigDecimal minIncrement, Instant startsAt, Instant endsAt,
            Instant now) {
        this.seller = seller;
        this.title = title;
        this.description = description == null ? "" : description;
        this.category = category;
        this.condition = condition;
        this.city = city;
        this.startingPrice = startingPrice;
        this.minIncrement = minIncrement;
        this.createdAt = now;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.status = startsAt.isAfter(now) ? AuctionStatus.SCHEDULED : AuctionStatus.ACTIVE;
    }

    public BigDecimal nextMinimumBid() {
        return currentPrice == null ? startingPrice : currentPrice.add(minIncrement);
    }

    public boolean isOpenForBids(Instant now) {
        boolean liveStatus = status == AuctionStatus.ACTIVE || status == AuctionStatus.SCHEDULED;
        return liveStatus && !now.isBefore(startsAt) && now.isBefore(endsAt);
    }

    public void acceptBid(User bidder, BigDecimal amount, Instant now) {
        if (!isOpenForBids(now)) {
            throw ApiException.conflict("This auction is not open for bidding");
        }
        if (seller.getId().equals(bidder.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot bid on your own auction");
        }
        if (highestBidder != null && highestBidder.getId().equals(bidder.getId())) {
            throw ApiException.conflict("You are already the highest bidder");
        }
        BigDecimal minimum = nextMinimumBid();
        if (amount.compareTo(minimum) < 0) {
            throw ApiException.conflict("Bid must be at least " + minimum.toPlainString());
        }
        status = AuctionStatus.ACTIVE;
        currentPrice = amount;
        highestBidder = bidder;
        bidCount++;
        if (Duration.between(now, endsAt).compareTo(ANTI_SNIPING_WINDOW) < 0) {
            endsAt = now.plus(ANTI_SNIPING_WINDOW);
        }
    }

    public void cancel(long requesterId) {
        if (!seller.getId().equals(requesterId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the seller can cancel this auction");
        }
        if (status != AuctionStatus.ACTIVE && status != AuctionStatus.SCHEDULED) {
            throw ApiException.conflict("Only a scheduled or active auction can be cancelled");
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

    public Category getCategory() {
        return category;
    }

    public ItemCondition getCondition() {
        return condition;
    }

    public String getCity() {
        return city;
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

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }
}
