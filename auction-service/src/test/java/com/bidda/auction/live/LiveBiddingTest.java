package com.bidda.auction.live;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.auction.service.AuctionService;
import com.bidda.auction.bid.dto.PlaceBidRequest;
import com.bidda.auction.bid.service.BidService;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LiveBiddingTest {

    @LocalServerPort
    private int port;

    @Autowired
    private BidService bidService;

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private AuctionRepository auctionRepository;

    @Autowired
    private UserRepository userRepository;

    private WebSocketStompClient stompClient;

    @AfterEach
    void stopClient() {
        if (stompClient != null) {
            stompClient.stop();
        }
    }

    @Test
    void viewersReceiveNewBidsInstantly() throws Exception {
        User seller = userRepository.save(newUser());
        User buyer = userRepository.save(newUser());
        long auctionId = newAuction(seller);
        BlockingQueue<Map<String, Object>> updates = subscribe(auctionId);

        bidService.placeBid(auctionId, buyer.getId(), new PlaceBidRequest(new BigDecimal("1000.00")));

        Map<String, Object> update = updates.poll(10, TimeUnit.SECONDS);
        assertThat(update).isNotNull();
        assertThat(update.get("type")).isEqualTo("BID_PLACED");
        assertThat(update.get("auctionId")).isEqualTo((int) auctionId);
        assertThat(update.get("bidCount")).isEqualTo(1);
        assertThat(update.get("highestBidder").toString()).contains("***");
    }

    @Test
    void viewersAreToldWhenAnAuctionIsCancelled() throws Exception {
        User seller = userRepository.save(newUser());
        long auctionId = newAuction(seller);
        BlockingQueue<Map<String, Object>> updates = subscribe(auctionId);

        auctionService.cancel(auctionId, seller.getId());

        Map<String, Object> update = updates.poll(10, TimeUnit.SECONDS);
        assertThat(update).isNotNull();
        assertThat(update.get("type")).isEqualTo("AUCTION_CANCELLED");
        assertThat(update.get("status")).isEqualTo("CANCELLED");
    }

    @Test
    void rejectedBidsAreNotBroadcast() throws Exception {
        User seller = userRepository.save(newUser());
        long auctionId = newAuction(seller);
        BlockingQueue<Map<String, Object>> updates = subscribe(auctionId);

        try {
            bidService.placeBid(auctionId, seller.getId(), new PlaceBidRequest(new BigDecimal("1000.00")));
        } catch (RuntimeException expected) {
            // the seller is not allowed to bid
        }

        assertThat(updates.poll(2, TimeUnit.SECONDS)).isNull();
    }

    private BlockingQueue<Map<String, Object>> subscribe(long auctionId) throws Exception {
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());
        StompSession session = stompClient
                .connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {
                })
                .get(10, TimeUnit.SECONDS);

        BlockingQueue<Map<String, Object>> updates = new LinkedBlockingQueue<>();
        session.subscribe("/topic/auctions/" + auctionId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) {
                updates.add((Map<String, Object>) payload);
            }
        });
        Thread.sleep(500);
        return updates;
    }

    private long newAuction(User seller) {
        Instant now = Instant.now();
        Auction auction = new Auction(seller, "Live test lot", "", Category.OTHER, ItemCondition.USED, "Chennai",
                new BigDecimal("1000.00"), new BigDecimal("100.00"), now, now.plus(1, ChronoUnit.DAYS), now);
        auction.publish(seller.getId(), 3, 3, now);
        return auctionRepository.save(auction).getId();
    }

    private static User newUser() {
        String name = "w_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return new User(name, name + "@example.com", "not-a-real-hash");
    }
}
