package com.bidda.auction.photo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.support.AuctionTestData;
import com.bidda.auction.support.AuthHelper;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PhotoFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publishingNeedsAtLeastThreePhotos() throws Exception {
        String token = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createDraft(mockMvc, token, "Sony headphones", null,
                Instant.now().plus(1, ChronoUnit.DAYS));

        AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG).andExpect(status().isCreated());
        AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG).andExpect(status().isCreated());
        AuctionTestData.publish(mockMvc, token, id).andExpect(status().isBadRequest());

        AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG).andExpect(status().isCreated());
        AuctionTestData.publish(mockMvc, token, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG).andExpect(status().isConflict());
    }

    @Test
    void atMostTenPhotos() throws Exception {
        String token = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createDraft(mockMvc, token, "Bookshelf", null,
                Instant.now().plus(1, ChronoUnit.DAYS));

        for (int i = 0; i < 10; i++) {
            AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG).andExpect(status().isCreated());
        }
        AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG).andExpect(status().isConflict());
    }

    @Test
    void nonImageFilesAreRejected() throws Exception {
        String token = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createDraft(mockMvc, token, "Desk lamp", null,
                Instant.now().plus(1, ChronoUnit.DAYS));

        byte[] script = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);
        AuctionTestData.uploadPhoto(mockMvc, token, id, script).andExpect(status().isBadRequest());
    }

    @Test
    void onlySellerCanUploadOrDelete() throws Exception {
        String sellerToken = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String otherToken = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createDraft(mockMvc, sellerToken, "Guitar", null,
                Instant.now().plus(1, ChronoUnit.DAYS));

        AuctionTestData.uploadPhoto(mockMvc, otherToken, id, AuctionTestData.PNG).andExpect(status().isForbidden());

        String body = AuctionTestData.uploadPhoto(mockMvc, sellerToken, id, AuctionTestData.PNG)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int photoId = JsonPath.read(body, "$.id");

        mockMvc.perform(delete("/api/v1/auctions/" + id + "/photos/" + photoId).header("Authorization", otherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/auctions/" + id + "/photos/" + photoId).header("Authorization", sellerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void photosAreServedPublicly() throws Exception {
        String token = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createDraft(mockMvc, token, "Cycle", null, Instant.now().plus(1, ChronoUnit.DAYS));
        String body = AuctionTestData.uploadPhoto(mockMvc, token, id, AuctionTestData.PNG)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(body, "$.url");

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(AuctionTestData.PNG));

        mockMvc.perform(get("/api/v1/photos/application.yml")).andExpect(status().isNotFound());
    }

    @Test
    void draftsAreHiddenFromOtherUsers() throws Exception {
        String sellerToken = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        String otherToken = AuthHelper.registerAndLogin(mockMvc, AuthHelper.newUsername());
        long id = AuctionTestData.createDraft(mockMvc, sellerToken, "Secret draft", null,
                Instant.now().plus(1, ChronoUnit.DAYS));

        mockMvc.perform(get("/api/v1/auctions/" + id)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/auctions/" + id).header("Authorization", otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/auctions/" + id).header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }
}
