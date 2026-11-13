package com.bidda.prototype;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Auction {

    private final long id;
    private final String title;
    private final BigDecimal startingPrice;
    private AuctionStatus status = AuctionStatus.OPEN;
    private final List<Bid> bids = new ArrayList<>();

    public Auction(long id, String title, BigDecimal startingPrice) {
        this.id = id;
        this.title = title;
        this.startingPrice = startingPrice;
    }

    public Bid placeBid(String bidderName, BigDecimal amount) {
        if (status != AuctionStatus.OPEN) {
            throw new IllegalStateException("Auction '" + title + "' is closed");
        }

        Optional<Bid> highest = getHighestBid();
        if (highest.isEmpty() && amount.compareTo(startingPrice) < 0) {
            throw new IllegalArgumentException(
                    "Bid of " + amount + " is below the starting price of " + startingPrice);
        }
        if (highest.isPresent() && amount.compareTo(highest.get().amount()) <= 0) {
            throw new IllegalArgumentException(
                    "Bid of " + amount + " must be higher than the current bid of " + highest.get().amount());
        }

        Bid bid = new Bid(bidderName, amount, Instant.now());
        bids.add(bid);
        return bid;
    }

    public Optional<Bid> getHighestBid() {
        if (bids.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(bids.get(bids.size() - 1));
    }

    public void close() {
        status = AuctionStatus.CLOSED;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getStartingPrice() {
        return startingPrice;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public List<Bid> getBids() {
        return List.copyOf(bids);
    }
}
