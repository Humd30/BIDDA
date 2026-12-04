package com.bidda.auction.auction;

import static org.hamcrest.Matchers.hasItem;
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
import com.bidda.auction.support.AuthHelper;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuctionFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sellerCreatesAuctionAndAnyoneCanViewIt() throws Exception {
        String seller = AuthHelper.newUsername();
        String token = AuthHelper.registerAndLogin(mockMvc, seller);

        String body = createAuction(token, "Royal Enfield Classic 350", Instant.now().plus(2, ChronoUnit.DAYS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sellerUsername").value(seller))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.bidCount").value(0))
                .andExpect(jsonPath("$.category").value("VEHICLES"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/api/v1/auctions/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Royal Enfield Classic 350"));

        mockMvc.perform(get("/api/v1/auctions").param("q", "enfield"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(id)));
    }

    @Test
    void creatingRequiresLogin() throws Exception {
        mockMvc.perform(post("/api/v1/auctions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(auctionJson("No token", Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void auctionMustEndInTheFuture() throws Exception {
        String token = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        createAuction(token, "Too late", Instant.now().minus(1, ChronoUnit.HOURS))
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

        String body = createAuction(sellerToken, "Vintage HMT watch", Instant.now().plus(1, ChronoUnit.DAYS))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.id");

        mockMvc.perform(post("/api/v1/auctions/" + id + "/cancel").header("Authorization", otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/auctions/" + id + "/cancel").header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private ResultActions createAuction(String token, String title, Instant endsAt) throws Exception {
        return mockMvc.perform(post("/api/v1/auctions")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(auctionJson(title, endsAt)));
    }

    private static String auctionJson(String title, Instant endsAt) {
        return """
                {"title":"%s","description":"Well kept","category":"VEHICLES","condition":"USED","city":"Bengaluru",
                 "startingPrice":150000.00,"minIncrement":1000.00,"endsAt":"%s"}
                """.formatted(title, endsAt);
    }
}
