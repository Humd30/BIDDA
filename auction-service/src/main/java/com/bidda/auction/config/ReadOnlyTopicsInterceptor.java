package com.bidda.auction.config;

import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;

public class ReadOnlyTopicsInterceptor implements ChannelInterceptor {

    private static final Pattern AUCTION_TOPIC = Pattern.compile("^/topic/auctions/\\d+$");

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.SEND) {
            throw new MessageDeliveryException("Clients cannot publish messages");
        }
        if (command == StompCommand.SUBSCRIBE) {
            String destination = accessor.getDestination();
            if (destination == null || !AUCTION_TOPIC.matcher(destination).matches()) {
                throw new MessageDeliveryException("Unknown destination");
            }
        }
        return message;
    }
}
