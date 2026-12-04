package com.bidda.auction.bid;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.bid.dto.PlaceBidRequest;
import com.bidda.auction.bid.repository.BidRepository;
import com.bidda.auction.bid.service.BidService;
import com.bidda.auction.common.ApiException;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BidConcurrencyTest {

    private static final int BIDDERS = 20;

    @Autowired
    private BidService bidService;

    @Autowired
    private AuctionRepository auctionRepository;

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void sameAmountAtTheSameMomentHasExactlyOneWinner() throws Exception {
        Auction auction = newAuction();
        List<User> bidders = newUsers(BIDDERS);

        List<Boolean> results = runConcurrently(bidders, i -> new BigDecimal("20000.00"), auction.getId());

        assertThat(results).filteredOn(accepted -> accepted).hasSize(1);
        Auction saved = auctionRepository.findById(auction.getId()).orElseThrow();
        assertThat(saved.getBidCount()).isEqualTo(1);
        assertThat(bidRepository.countByAuctionId(auction.getId())).isEqualTo(1);
    }

    @Test
    void manyDifferentBidsKeepTheAuctionConsistent() throws Exception {
        Auction auction = newAuction();
        List<User> bidders = newUsers(BIDDERS);

        List<Boolean> results = runConcurrently(bidders,
                i -> new BigDecimal("20000.00").add(new BigDecimal("1000.00").multiply(BigDecimal.valueOf(i))),
                auction.getId());

        long accepted = results.stream().filter(ok -> ok).count();
        Auction saved = auctionRepository.findById(auction.getId()).orElseThrow();
        assertThat(accepted).isGreaterThanOrEqualTo(1);
        assertThat(saved.getBidCount()).isEqualTo((int) accepted);
        assertThat(bidRepository.countByAuctionId(auction.getId())).isEqualTo(accepted);
        BigDecimal highestStored = bidRepository
                .findByAuctionIdOrderByAmountDesc(auction.getId(), org.springframework.data.domain.PageRequest.of(0, 1))
                .getContent().get(0).getAmount();
        assertThat(saved.getCurrentPrice()).isEqualByComparingTo(highestStored);
    }

    private List<Boolean> runConcurrently(List<User> bidders, java.util.function.IntFunction<BigDecimal> amountFor,
            long auctionId) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(bidders.size());
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < bidders.size(); i++) {
            long bidderId = bidders.get(i).getId();
            BigDecimal amount = amountFor.apply(i);
            futures.add(pool.submit(() -> {
                startGate.await();
                try {
                    bidService.placeBid(auctionId, bidderId, new PlaceBidRequest(amount));
                    return true;
                } catch (ApiException rejected) {
                    return false;
                }
            }));
        }
        startGate.countDown();
        List<Boolean> results = new ArrayList<>();
        for (Future<Boolean> future : futures) {
            results.add(future.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();
        return results;
    }

    private Auction newAuction() {
        User seller = userRepository.save(newUser());
        Instant now = Instant.now();
        Auction auction = new Auction(seller, "Concurrency test lot", "", Category.OTHER,
                ItemCondition.USED, "Mumbai", new BigDecimal("20000.00"), new BigDecimal("500.00"),
                now, now.plus(1, ChronoUnit.DAYS), now);
        auction.publish(seller.getId(), 3, 3, now);
        return auctionRepository.save(auction);
    }

    private List<User> newUsers(int count) {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            users.add(userRepository.save(newUser()));
        }
        return users;
    }

    private static User newUser() {
        String name = "c_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return new User(name, name + "@example.com", "not-a-real-hash");
    }
}
