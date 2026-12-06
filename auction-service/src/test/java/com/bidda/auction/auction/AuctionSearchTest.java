package com.bidda.auction.auction;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuctionSearchTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuctionRepository auctionRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void fullTextSearchFindsWordsInTitleAndDescription() throws Exception {
        String city = uniqueCity();
        listing("Royal Enfield Classic 350", "Single owner, well kept", Category.VEHICLES, ItemCondition.USED, city,
                "150000.00");
        listing("Honda Activa 6G", "Scooter with new tyres", Category.VEHICLES, ItemCondition.USED, city, "60000.00");
        listing("Hero mountain cycle", "Lightweight bike for trails", Category.SPORTS, ItemCondition.USED, city,
                "8000.00");

        search(city, "q", "enfield")
                .andExpect(jsonPath("$.content[*].title", contains("Royal Enfield Classic 350")));

        search(city, "q", "bikes")
                .andExpect(jsonPath("$.content[*].title", contains("Hero mountain cycle")));

        search(city, "q", "scooter tyres")
                .andExpect(jsonPath("$.content[*].title", contains("Honda Activa 6G")));
    }

    @Test
    void quotedPhraseMatchesExactly() throws Exception {
        String city = uniqueCity();
        listing("Red apple iPhone case", "", Category.MOBILES, ItemCondition.NEW, city, "500.00");
        listing("Apple red iPhone cover", "", Category.MOBILES, ItemCondition.NEW, city, "500.00");

        search(city, "q", "\"red apple\"")
                .andExpect(jsonPath("$.content[*].title", contains("Red apple iPhone case")));
    }

    @Test
    void partialWordsStillMatchTitles() throws Exception {
        String city = uniqueCity();
        listing("iPhone 13 128GB", "", Category.MOBILES, ItemCondition.USED, city, "30000.00");

        search(city, "q", "iph")
                .andExpect(jsonPath("$.content[*].title", contains("iPhone 13 128GB")));
    }

    @Test
    void filtersCombine() throws Exception {
        String city = uniqueCity();
        listing("Cheap phone", "", Category.MOBILES, ItemCondition.USED, city, "1000.00");
        listing("Mid phone", "", Category.MOBILES, ItemCondition.USED, city, "5000.00");
        listing("New mid phone", "", Category.MOBILES, ItemCondition.NEW, city, "5000.00");
        listing("Mid laptop", "", Category.ELECTRONICS, ItemCondition.USED, city, "5000.00");
        listing("Expensive phone", "", Category.MOBILES, ItemCondition.USED, city, "20000.00");

        search(city, "category", "MOBILES", "condition", "USED", "minPrice", "2000", "maxPrice", "10000")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[*].title", contains("Mid phone")));
    }

    @Test
    void sortsByPrice() throws Exception {
        String city = uniqueCity();
        listing("Lamp B", "", Category.HOME_AND_FURNITURE, ItemCondition.USED, city, "700.00");
        listing("Lamp A", "", Category.HOME_AND_FURNITURE, ItemCondition.USED, city, "300.00");
        listing("Lamp C", "", Category.HOME_AND_FURNITURE, ItemCondition.USED, city, "900.00");

        search(city, "sort", "PRICE_LOW")
                .andExpect(jsonPath("$.content[*].title", contains("Lamp A", "Lamp B", "Lamp C")));
        search(city, "sort", "PRICE_HIGH")
                .andExpect(jsonPath("$.content[*].title", contains("Lamp C", "Lamp B", "Lamp A")));
    }

    @Test
    void cityMatchIgnoresCase() throws Exception {
        String city = uniqueCity();
        listing("Study table", "", Category.HOME_AND_FURNITURE, ItemCondition.USED, city, "2500.00");

        mockMvc.perform(get("/api/v1/auctions").param("city", city.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", containsInAnyOrder("Study table")));
    }

    @Test
    void invalidFiltersAreRejected() throws Exception {
        mockMvc.perform(get("/api/v1/auctions").param("status", "DRAFT")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/auctions").param("minPrice", "500").param("maxPrice", "100"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/auctions").param("category", "SPACESHIPS")).andExpect(status().isBadRequest());
    }

    @Test
    void filterOptionsArePublished() throws Exception {
        String city = uniqueCity();
        listing("Bookshelf", "", Category.HOME_AND_FURNITURE, ItemCondition.USED, city, "1500.00");

        mockMvc.perform(get("/api/v1/auctions/filters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories", hasItem("VEHICLES")))
                .andExpect(jsonPath("$.sorts", hasItem("PRICE_LOW")))
                .andExpect(jsonPath("$.cities", hasItem(city)));
    }

    private ResultActions search(String city, String... params) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/v1/auctions").param("city", city);
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request).andExpect(status().isOk());
    }

    private void listing(String title, String description, Category category, ItemCondition condition, String city,
            String startingPrice) {
        User seller = userRepository.save(newUser());
        Instant now = Instant.now();
        Auction auction = new Auction(seller, title, description, category, condition, city,
                new BigDecimal(startingPrice), new BigDecimal("100.00"), now, now.plus(1, ChronoUnit.DAYS), now);
        auction.publish(seller.getId(), 3, 3, now);
        auctionRepository.save(auction);
    }

    private static String uniqueCity() {
        return "City" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    private static User newUser() {
        String name = "s_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return new User(name, name + "@example.com", "not-a-real-hash");
    }
}
