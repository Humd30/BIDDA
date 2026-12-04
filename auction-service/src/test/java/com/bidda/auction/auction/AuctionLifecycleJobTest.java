package com.bidda.auction.auction;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.auction.scheduler.AuctionLifecycleJob;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AuctionLifecycleJobTest {

    @Autowired
    private AuctionLifecycleJob job;

    @Autowired
    private AuctionRepository auctionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void endedAuctionIsClosedAndKeepsItsWinner() {
        User seller = userRepository.save(newUser());
        User buyer = userRepository.save(newUser());
        Instant past = Instant.now().minus(2, ChronoUnit.HOURS);

        Auction auction = newAuction(seller, past, past.plus(1, ChronoUnit.HOURS), past);
        auction.publish(seller.getId(), 3, 3, past);
        auction.acceptBid(buyer, new BigDecimal("1000.00"), past.plus(10, ChronoUnit.MINUTES));
        long id = auctionRepository.save(auction).getId();

        job.run();

        Auction saved = auctionRepository.findWithUsersById(id).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(AuctionStatus.ENDED);
        assertThat(saved.getHighestBidder().getId()).isEqualTo(buyer.getId());
    }

    @Test
    void scheduledAuctionStartsWhenItsTimeComes() {
        User seller = userRepository.save(newUser());
        Instant now = Instant.now();
        Instant createdAt = now.minus(2, ChronoUnit.HOURS);

        Auction auction = newAuction(seller, now.minus(1, ChronoUnit.MINUTES), now.plus(1, ChronoUnit.DAYS), createdAt);
        auction.publish(seller.getId(), 3, 3, createdAt);
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.SCHEDULED);
        long id = auctionRepository.save(auction).getId();

        job.run();

        assertThat(auctionRepository.findById(id).orElseThrow().getStatus()).isEqualTo(AuctionStatus.ACTIVE);
    }

    @Test
    void runningAuctionIsLeftAlone() {
        User seller = userRepository.save(newUser());
        Instant now = Instant.now();
        Auction auction = newAuction(seller, now, now.plus(1, ChronoUnit.DAYS), now);
        auction.publish(seller.getId(), 3, 3, now);
        long id = auctionRepository.save(auction).getId();

        job.run();

        assertThat(auctionRepository.findById(id).orElseThrow().getStatus()).isEqualTo(AuctionStatus.ACTIVE);
    }

    private static Auction newAuction(User seller, Instant startsAt, Instant endsAt, Instant createdAt) {
        return new Auction(seller, "Lifecycle lot", "", Category.OTHER, ItemCondition.USED, "Delhi",
                new BigDecimal("1000.00"), new BigDecimal("100.00"), startsAt, endsAt, createdAt);
    }

    private static User newUser() {
        String name = "j_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return new User(name, name + "@example.com", "not-a-real-hash");
    }
}
