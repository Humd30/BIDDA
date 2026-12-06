package com.bidda.auction.auction.scheduler;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.bidda.auction.auction.entity.AuctionStatus;
import com.bidda.auction.auction.repository.AuctionRepository;
import com.bidda.auction.live.AuctionUpdate;
import com.bidda.auction.live.AuctionUpdateType;

@Component
public class AuctionLifecycleJob {

    private static final Logger log = LoggerFactory.getLogger(AuctionLifecycleJob.class);

    private final AuctionRepository auctionRepository;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher events;

    public AuctionLifecycleJob(AuctionRepository auctionRepository, PlatformTransactionManager transactionManager,
            ApplicationEventPublisher events) {
        this.auctionRepository = auctionRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.events = events;
    }

    @Scheduled(fixedDelayString = "${bidda.scheduler.delay-ms:5000}")
    public void run() {
        Instant now = Instant.now();
        startDueAuctions(now);
        endDueAuctions(now);
    }

    void startDueAuctions(Instant now) {
        Integer started = transactionTemplate.execute(status ->
                auctionRepository.updateStatusWhereStarted(AuctionStatus.SCHEDULED, AuctionStatus.ACTIVE, now));
        if (started != null && started > 0) {
            log.info("Started {} scheduled auction(s)", started);
        }
    }

    void endDueAuctions(Instant now) {
        List<Long> dueIds = auctionRepository.findIdsDueToEnd(
                List.of(AuctionStatus.ACTIVE, AuctionStatus.SCHEDULED), now);
        for (Long id : dueIds) {
            transactionTemplate.executeWithoutResult(status ->
                    auctionRepository.findByIdForUpdate(id).ifPresent(auction -> {
                        if (auction.end(now)) {
                            log.info("Auction {} ended with {} bid(s)", id, auction.getBidCount());
                            events.publishEvent(AuctionUpdate.of(AuctionUpdateType.AUCTION_ENDED, auction, null));
                        }
                    }));
        }
    }
}
