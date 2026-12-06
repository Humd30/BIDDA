package com.bidda.auction.live;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AuctionUpdateBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public AuctionUpdateBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener
    public void broadcast(AuctionUpdate update) {
        messagingTemplate.convertAndSend(update.topic(), update);
    }
}
