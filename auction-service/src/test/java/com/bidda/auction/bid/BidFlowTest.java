package com.bidda.auction.bid;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.support.AuctionTestData;
import com.bidda.auction.support.AuthHelper;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BidFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void buyerBidsAndHistoryIsPublic() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String buyer = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long auctionId = AuctionTestData.createAuction(mockMvc, seller, null, Instant.now().plus(1, ChronoUnit.DAYS));

        bid(buyer, auctionId, "20000.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bidCount").value(1))
                .andExpect(jsonPath("$.bid.bidder").value(org.hamcrest.Matchers.containsString("***")));

        mockMvc.perform(get("/api/v1/auctions/" + auctionId + "/bids"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void bidBelowMinimumIsRejected() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String first = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String second = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long auctionId = AuctionTestData.createAuction(mockMvc, seller, null, Instant.now().plus(1, ChronoUnit.DAYS));

        bid(first, auctionId, "19999.00").andExpect(status().isConflict());
        bid(first, auctionId, "20000.00").andExpect(status().isCreated());
        bid(second, auctionId, "20400.00").andExpect(status().isConflict());
        bid(second, auctionId, "20500.00").andExpect(status().isCreated());
    }

    @Test
    void sellerCannotBidOnOwnAuction() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long auctionId = AuctionTestData.createAuction(mockMvc, seller, null, Instant.now().plus(1, ChronoUnit.DAYS));

        bid(seller, auctionId, "25000.00").andExpect(status().isForbidden());
    }

    @Test
    void highestBidderCannotOutbidThemselves() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String buyer = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long auctionId = AuctionTestData.createAuction(mockMvc, seller, null, Instant.now().plus(1, ChronoUnit.DAYS));

        bid(buyer, auctionId, "20000.00").andExpect(status().isCreated());
        bid(buyer, auctionId, "30000.00").andExpect(status().isConflict());
    }

    @Test
    void scheduledAuctionRejectsBidsUntilItStarts() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String buyer = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        Instant startsAt = Instant.now().plus(1, ChronoUnit.HOURS);
        long auctionId = AuctionTestData.createAuction(mockMvc, seller, startsAt, startsAt.plus(1, ChronoUnit.DAYS));

        mockMvc.perform(get("/api/v1/auctions/" + auctionId))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
        bid(buyer, auctionId, "20000.00").andExpect(status().isConflict());
    }

    @Test
    void lateBidExtendsTheAuction() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String buyer = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        Instant originalEnd = Instant.now().plus(90, ChronoUnit.SECONDS);
        long auctionId = AuctionTestData.createAuction(mockMvc, seller, null, originalEnd);

        String body = bid(buyer, auctionId, "20000.00")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Instant newEnd = Instant.parse(JsonPath.read(body, "$.endsAt"));
        assertThat(newEnd).isAfter(originalEnd);
    }

    @Test
    void biddingRequiresLogin() throws Exception {
        mockMvc.perform(post("/api/v1/auctions/1/bids")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1000.00}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions bid(String token, long auctionId, String amount) throws Exception {
        return mockMvc.perform(post("/api/v1/auctions/" + auctionId + "/bids")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":" + amount + "}"));
    }
}
