package com.bidda.prototype;

import java.math.BigDecimal;

public class Main {

    public static void main(String[] args) {
        Auction auction = new Auction(1, "Royal Enfield Classic 350", new BigDecimal("150000"));
        System.out.println("Auction opened: " + auction.getTitle() + ", starting at Rs " + auction.getStartingPrice());

        tryBid(auction, "Rahul", "150000");
        tryBid(auction, "Priya", "155000");
        tryBid(auction, "Amit", "152000");
        tryBid(auction, "Rahul", "160000.50");

        auction.close();
        System.out.println("Auction closed.");

        tryBid(auction, "Sneha", "200000");

        auction.getHighestBid().ifPresentOrElse(
                winner -> System.out.println("Winner: " + winner.bidderName() + " at Rs " + winner.amount()),
                () -> System.out.println("No bids were placed."));
        System.out.println("Total bids: " + auction.getBids().size());
    }

    private static void tryBid(Auction auction, String bidder, String amount) {
        try {
            Bid bid = auction.placeBid(bidder, new BigDecimal(amount));
            System.out.println("  OK   " + bid.bidderName() + " bid Rs " + bid.amount());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("  FAIL " + bidder + ": " + e.getMessage());
        }
    }
}
