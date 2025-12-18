package com.example.chatroom.channel;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ChannelAuthorizationInterceptor implements ChannelInterceptor {

    private static final Pattern TOPIC_CHANNEL = Pattern.compile("^/topic/channel/(\\d+)$");
    private static final Pattern TOPIC_TYPING = Pattern.compile("^/topic/typing/(\\d+)$");
    private static final Pattern TOPIC_READ = Pattern.compile("^/topic/read/(\\d+)$");
    private static final Pattern APP_CHAT = Pattern.compile("^/app/chat/(\\d+)$");
    private static final Pattern APP_TYPING = Pattern.compile("^/app/typing/(\\d+)$");

    private final ChannelAccessService channelAccessService;

    public ChannelAuthorizationInterceptor(ChannelAccessService channelAccessService) {
        this.channelAccessService = channelAccessService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();
        if (command == null) return message;

        if (StompCommand.SEND.equals(command) || StompCommand.SUBSCRIBE.equals(command)) {
            String destination = accessor.getDestination();
            if (destination == null) return message;

            Long userId = resolveUserId(accessor.getUser(), accessor.getSessionAttributes());
            if (userId == null) {
                throw new IllegalArgumentException("未认证的连接");
            }

            Long channelId = extractChannelId(command, destination);
            if (channelId != null) {
                channelAccessService.requireCanAccessWs(channelId, userId);
            }
        }

        return message;
    }

    private Long resolveUserId(Principal principal, Map<String, Object> sessionAttrs) {
        if (principal != null) {
            try {
                return Long.valueOf(principal.getName());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        if (sessionAttrs == null) return null;
        Object value = sessionAttrs.get("userId");
        if (value instanceof Long v) return v;
        if (value instanceof String s) {
            try {
                return Long.valueOf(s);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Long extractChannelId(StompCommand command, String destination) {
        Matcher m;
        if (StompCommand.SUBSCRIBE.equals(command)) {
            m = TOPIC_CHANNEL.matcher(destination);
            if (m.matches()) return Long.valueOf(m.group(1));
            m = TOPIC_TYPING.matcher(destination);
            if (m.matches()) return Long.valueOf(m.group(1));
            m = TOPIC_READ.matcher(destination);
            if (m.matches()) return Long.valueOf(m.group(1));
            return null;
        }

        m = APP_CHAT.matcher(destination);
        if (m.matches()) return Long.valueOf(m.group(1));
        m = APP_TYPING.matcher(destination);
        if (m.matches()) return Long.valueOf(m.group(1));
        return null;
    }
}

