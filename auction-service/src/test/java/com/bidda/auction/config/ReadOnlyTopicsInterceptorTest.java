package com.bidda.auction.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

class ReadOnlyTopicsInterceptorTest {

    private final ReadOnlyTopicsInterceptor interceptor = new ReadOnlyTopicsInterceptor();

    @Test
    void allowsSubscribingToAnAuction() {
        assertThat(interceptor.preSend(frame(StompCommand.SUBSCRIBE, "/topic/auctions/42"), null)).isNotNull();
    }

    @Test
    void rejectsSubscribingToOtherTopics() {
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, "/topic/admin"), null))
                .isInstanceOf(MessageDeliveryException.class);
    }

    @Test
    void rejectsClientsPublishingFakeUpdates() {
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.SEND, "/topic/auctions/42"), null))
                .isInstanceOf(MessageDeliveryException.class);
    }

    private static Message<byte[]> frame(StompCommand command, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
