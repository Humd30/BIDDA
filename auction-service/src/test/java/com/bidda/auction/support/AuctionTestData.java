package com.bidda.auction.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

public final class AuctionTestData {

    private AuctionTestData() {
    }

    public static long createAuction(MockMvc mockMvc, String token, Instant startsAt, Instant endsAt)
            throws Exception {
        String startsAtJson = startsAt == null ? "null" : "\"" + startsAt + "\"";
        String body = mockMvc.perform(post("/api/v1/auctions")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Canon EOS 1500D","description":"Two lenses","category":"ELECTRONICS",
                                 "condition":"USED","city":"Lucknow","startingPrice":20000.00,"minIncrement":500.00,
                                 "startsAt":%s,"endsAt":"%s"}
                                """.formatted(startsAtJson, endsAt)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
