package com.bidda.auction.demo;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.bidda.auction.auction.entity.Auction;
import com.bidda.auction.auction.entity.Category;
import com.bidda.auction.auction.entity.ItemCondition;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.bid.entity.Bid;
import com.bidda.auction.bid.repository.BidRepository;
import com.bidda.auction.photo.entity.AuctionPhoto;
import com.bidda.auction.photo.repository.AuctionPhotoRepository;
import com.bidda.auction.photo.service.PhotoStorage;
import com.bidda.auction.user.entity.User;
import com.bidda.auction.user.repository.UserRepository;

@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    public static final String PASSWORD = "demo12345";

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final AuctionPhotoRepository photoRepository;
    private final BidRepository bidRepository;
    private final PhotoStorage photoStorage;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    public DemoDataLoader(UserRepository userRepository, AuctionRepository auctionRepository,
            AuctionPhotoRepository photoRepository, BidRepository bidRepository, PhotoStorage photoStorage,
            PasswordEncoder passwordEncoder, PlatformTransactionManager transactionManager) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.photoRepository = photoRepository;
        this.bidRepository = bidRepository;
        this.photoStorage = photoStorage;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByUsername("demo_seller")) {
            log.info("Demo data already present");
            return;
        }
        transactionTemplate.executeWithoutResult(status -> load());
        log.info("Demo data loaded. Log in as demo_seller, demo_buyer or demo_rival with password {}", PASSWORD);
    }

    private void load() {
        User seller = user("demo_seller");
        User buyer = user("demo_buyer");
        User rival = user("demo_rival");
        List<User> bidders = List.of(buyer, rival);
        Instant now = Instant.now();

        listing(seller, bidders, "Royal Enfield Classic 350 (2021)",
                "Single owner, 14,000 km, all service records. New tyres and battery.",
                Category.VEHICLES, ItemCondition.USED, "Bengaluru", 150000, 1000, now, hours(-20), hours(30),
                new Color(124, 58, 237), 3);
        listing(seller, bidders, "iPhone 13 128GB Midnight",
                "Battery health 88%. Box, bill and charger included. No scratches.",
                Category.MOBILES, ItemCondition.USED, "Mumbai", 25000, 500, now, hours(-10), minutes(4),
                new Color(14, 165, 233), 4);
        listing(seller, bidders, "Vintage HMT Janata wristwatch",
                "Hand-wound, keeps good time. Serviced last year. A true collector's piece.",
                Category.COLLECTIBLES, ItemCondition.USED, "Lucknow", 3000, 200, now, hours(-5), hours(48),
                new Color(245, 158, 11), 0);
        listing(seller, bidders, "Canon EOS 1500D with 18-55mm and 55-250mm lenses",
                "Shutter count around 6,000. Bag, two batteries and 64GB card included.",
                Category.ELECTRONICS, ItemCondition.LIKE_NEW, "Pune", 20000, 500, now, hours(-30), hours(26),
                new Color(16, 185, 129), 2);
        listing(seller, bidders, "Sheesham wood study table",
                "Solid wood, 4 ft wide with two drawers. Pickup only.",
                Category.HOME_AND_FURNITURE, ItemCondition.USED, "Delhi", 4000, 250, now, hours(-8), hours(9),
                new Color(239, 68, 68), 2);
        listing(seller, bidders, "Hero Sprint 26T mountain cycle",
                "21 gears, front suspension, disc brakes. Ridden for one season.",
                Category.SPORTS, ItemCondition.USED, "Chennai", 5500, 250, now, hours(-2), hours(72),
                new Color(20, 184, 166), 0);
        listing(seller, bidders, "Harry Potter complete box set (paperback)",
                "All seven books, read once, like new.",
                Category.BOOKS, ItemCondition.LIKE_NEW, "Hyderabad", 1800, 100, now, minutes(3), hours(24),
                new Color(59, 130, 246), 0);
        listing(seller, bidders, "Madhubani painting on handmade paper",
                "Original artwork, 18 x 24 inches, signed by the artist.",
                Category.ART, ItemCondition.NEW, "Patna", 6000, 500, now, hours(2), hours(50),
                new Color(217, 70, 239), 0);
        Auction ended = listing(seller, bidders, "Sony WH-1000XM4 headphones",
                "Noise cancelling, with case and cables. Sold already!",
                Category.ELECTRONICS, ItemCondition.USED, "Kolkata", 9000, 500, now.minus(Duration.ofDays(3)),
                hours(0), hours(48), new Color(71, 85, 105), 3);
        ended.end(now);
    }

    private User user(String username) {
        return userRepository.save(new User(username, username + "@example.com", passwordEncoder.encode(PASSWORD)));
    }

    private Auction listing(User seller, List<User> bidders, String title, String description, Category category,
            ItemCondition condition, String city, int startingPrice, int minIncrement, Instant base,
            Duration startOffset, Duration endOffset, Color color, int bidCount) {
        Instant created = base.plus(startOffset).isBefore(base) ? base.plus(startOffset) : base;
        Instant startsAt = base.plus(startOffset);
        Instant endsAt = base.plus(endOffset);

        Auction auction = new Auction(seller, title, description, category, condition, city,
                BigDecimal.valueOf(startingPrice), BigDecimal.valueOf(minIncrement), startsAt, endsAt, created);
        auction.publish(seller.getId(), 3, 3, created);
        auctionRepository.save(auction);

        for (int i = 0; i < 3; i++) {
            byte[] png = photo(color, title, i);
            String fileName = photoStorage.store(png, "png");
            photoRepository.save(new AuctionPhoto(auction, fileName, "image/png", png.length, base));
        }

        Instant bidTime = startsAt.plus(Duration.ofMinutes(5));
        for (int i = 0; i < bidCount; i++) {
            User bidder = bidders.get(i % bidders.size());
            BigDecimal amount = auction.nextMinimumBid().add(BigDecimal.valueOf((long) minIncrement * (i % 2)));
            auction.acceptBid(bidder, amount, bidTime);
            bidRepository.save(new Bid(auction, bidder, amount, bidTime));
            bidTime = bidTime.plus(Duration.ofMinutes(7));
        }
        return auction;
    }

    private static Duration hours(long hours) {
        return Duration.ofHours(hours);
    }

    private static Duration minutes(long minutes) {
        return Duration.ofMinutes(minutes);
    }

    static byte[] photo(Color color, String title, int variant) {
        BufferedImage image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, color, 800, 600, color.darker().darker()));
        g.fillRect(0, 0, 800, 600);
        g.setColor(new Color(255, 255, 255, 45));
        g.fillOval(-120 + variant * 260, 260, 520, 520);
        g.fillOval(560 - variant * 120, -160, 360, 360);
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 42));
            String label = title.length() > 28 ? title.substring(0, 28) + "..." : title;
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, (800 - metrics.stringWidth(label)) / 2, 300);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 26));
            String caption = "Photo " + (variant + 1) + " of 3";
            g.drawString(caption, (800 - g.getFontMetrics().stringWidth(caption)) / 2, 350);
        } catch (RuntimeException | Error noFonts) {
            log.debug("Skipping demo photo text: {}", noFonts.getMessage());
        }
        g.dispose();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
