package com.bidda.auction.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

public final class AuctionTestData {

    public static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13};

    private AuctionTestData() {
    }

    public static long createAuction(MockMvc mockMvc, String token, Instant startsAt, Instant endsAt)
            throws Exception {
        long id = createDraft(mockMvc, token, "Canon EOS 1500D", startsAt, endsAt);
        for (int i = 0; i < 3; i++) {
            uploadPhoto(mockMvc, token, id, PNG).andExpect(status().isCreated());
        }
        publish(mockMvc, token, id).andExpect(status().isOk());
        return id;
    }

    public static long createDraft(MockMvc mockMvc, String token, String title, Instant startsAt, Instant endsAt)
            throws Exception {
        String startsAtJson = startsAt == null ? "null" : "\"" + startsAt + "\"";
        String body = mockMvc.perform(post("/api/v1/auctions")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","description":"Two lenses","category":"ELECTRONICS",
                                 "condition":"USED","city":"Lucknow","startingPrice":20000.00,"minIncrement":500.00,
                                 "startsAt":%s,"endsAt":"%s"}
                                """.formatted(title, startsAtJson, endsAt)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    public static ResultActions uploadPhoto(MockMvc mockMvc, String token, long auctionId, byte[] content)
            throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", content);
        return mockMvc.perform(multipart("/api/v1/auctions/" + auctionId + "/photos")
                .file(file)
                .header("Authorization", token));
    }

    public static ResultActions publish(MockMvc mockMvc, String token, long auctionId) throws Exception {
        return mockMvc.perform(post("/api/v1/auctions/" + auctionId + "/publish").header("Authorization", token));
    }
}
