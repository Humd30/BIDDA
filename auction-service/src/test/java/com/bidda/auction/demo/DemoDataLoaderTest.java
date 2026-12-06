package com.bidda.auction.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.bidda.auction.TestcontainersConfiguration;
import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.bid.repository.BidRepository;
import com.bidda.auction.user.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class DemoDataLoaderTest {

    @Autowired
    private DemoDataLoader loader;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuctionRepository auctionRepository;

    @Autowired
    private BidRepository bidRepository;

    @Test
    void loadsASampleMarketplaceOnlyOnce() {
        assertThat(userRepository.existsByUsername("demo_seller")).isTrue();
        assertThat(userRepository.existsByUsername("demo_buyer")).isTrue();
        long auctions = auctionRepository.count();
        long bids = bidRepository.count();
        assertThat(auctions).isEqualTo(9);
        assertThat(bids).isGreaterThan(0);
        assertThat(auctionRepository.findAll()).extracting(auction -> auction.getStatus())
                .contains(AuctionStatus.ACTIVE, AuctionStatus.SCHEDULED, AuctionStatus.ENDED);

        loader.run(null);

        assertThat(auctionRepository.count()).isEqualTo(auctions);
        assertThat(bidRepository.count()).isEqualTo(bids);
    }

    @Test
    void generatesRealPngPhotos() {
        byte[] png = DemoDataLoader.photo(java.awt.Color.BLUE, "Test item", 0);
        assertThat(png).startsWith((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
    }
}
