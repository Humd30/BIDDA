package com.bidda.auction.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.bidda.auction.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class StaticPagesTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/index.html", "/auction.html", "/my-bids.html", "/login.html", "/selling.html", "/sell.html"})
    void pagesArePublic(String page) throws Exception {
        mockMvc.perform(get(page))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/js/api.js")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/css/app.css", "/js/api.js", "/js/layout.js", "/js/live.js", "/js/home.js",
            "/js/auction.js", "/js/my-bids.js", "/js/login.js", "/js/selling.js", "/js/sell.js"})
    void assetsArePublic(String asset) throws Exception {
        mockMvc.perform(get(asset)).andExpect(status().isOk());
    }

    @Test
    void pagesSendAStrictContentSecurityPolicy() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void homePageServesIndex() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
    }
}
