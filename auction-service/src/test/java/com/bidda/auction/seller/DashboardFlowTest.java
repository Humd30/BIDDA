package com.bidda.auction.seller;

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

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.support.AuctionTestData;
import com.bidda.auction.support.AuthHelper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DashboardFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sellerSeesOwnListingsAndSummary() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        Instant endsAt = Instant.now().plus(1, ChronoUnit.DAYS);
        AuctionTestData.createDraft(mockMvc, seller, "Draft item", null, endsAt);
        AuctionTestData.createAuction(mockMvc, seller, null, endsAt);
        AuctionTestData.createAuction(mockMvc, seller, Instant.now().plus(1, ChronoUnit.HOURS), endsAt);

        mockMvc.perform(get("/api/v1/me/selling/summary").header("Authorization", seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts").value(1))
                .andExpect(jsonPath("$.active").value(1))
                .andExpect(jsonPath("$.scheduled").value(1))
                .andExpect(jsonPath("$.ended").value(0));

        mockMvc.perform(get("/api/v1/me/selling/auctions").header("Authorization", seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/api/v1/me/selling/auctions").param("status", "DRAFT").header("Authorization", seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void buyerSeesWinningThenOutbid() throws Exception {
        String seller = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String first = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String second = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createAuction(mockMvc, seller, null, Instant.now().plus(1, ChronoUnit.DAYS));

        bid(first, id, "20000.00");
        mockMvc.perform(get("/api/v1/me/bids").header("Authorization", first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].state").value("WINNING"))
                .andExpect(jsonPath("$.content[0].auction.id").value((int) id));

        bid(second, id, "21000.00");
        mockMvc.perform(get("/api/v1/me/bids").header("Authorization", first))
                .andExpect(jsonPath("$.content[0].state").value("OUTBID"));
        mockMvc.perform(get("/api/v1/me/bids").header("Authorization", second))
                .andExpect(jsonPath("$.content[0].state").value("WINNING"));
    }

    @Test
    void dashboardsRequireLogin() throws Exception {
        mockMvc.perform(get("/api/v1/me/selling/summary")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/bids")).andExpect(status().isUnauthorized());
    }

    private void bid(String token, long auctionId, String amount) throws Exception {
        mockMvc.perform(post("/api/v1/auctions/" + auctionId + "/bids")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + amount + "}"))
                .andExpect(status().isCreated());
    }
}
