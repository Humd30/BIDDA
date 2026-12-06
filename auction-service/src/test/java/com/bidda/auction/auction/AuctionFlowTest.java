package com.bidda.auction.auction;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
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
class AuctionFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publishedAuctionIsPublicAndSearchable() throws Exception {
        String seller = AuthHelper.newUsername();
        String token = AuthHelper.registerAndLogin(mockMvc, seller);
        long id = AuctionTestData.createAuction(mockMvc, token, null, Instant.now().plus(2, ChronoUnit.DAYS));

        mockMvc.perform(get("/api/v1/auctions/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerUsername").value(seller))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.category").value("ELECTRONICS"))
                .andExpect(jsonPath("$.photoUrls", hasSize(3)))
                .andExpect(jsonPath("$.photos", hasSize(3)))
                .andExpect(jsonPath("$.photos[0].id").isNumber());

        mockMvc.perform(get("/api/v1/auctions").param("q", "canon").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) id)));
    }

    @Test
    void creatingRequiresLogin() throws Exception {
        mockMvc.perform(post("/api/v1/auctions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No token\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void auctionMustEndInTheFuture() throws Exception {
        String token = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        mockMvc.perform(post("/api/v1/auctions")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Too late","category":"OTHER","condition":"USED","city":"Pune",
                                 "startingPrice":100.00,"minIncrement":10.00,"endsAt":"%s"}
                                """.formatted(Instant.now().minus(1, ChronoUnit.HOURS))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownAuctionIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/auctions/999999")).andExpect(status().isNotFound());
    }

    @Test
    void onlySellerCanCancel() throws Exception {
        String sellerToken = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String otherToken = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createAuction(mockMvc, sellerToken, null, Instant.now().plus(1, ChronoUnit.DAYS));

        mockMvc.perform(post("/api/v1/auctions/" + id + "/cancel").header("Authorization", otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auctions/" + id + "/cancel").header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
