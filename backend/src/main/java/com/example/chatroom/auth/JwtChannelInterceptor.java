package com.example.chatroom.auth;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Map;

@Component
public class JwtChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;

    public JwtChannelInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();
        if (command == null) return message;

        if (StompCommand.CONNECT.equals(command)) {
            Long userId = getUserIdFromHeaders(accessor);
            if (userId == null) {
                throw new IllegalArgumentException("缺少或无效的 Authorization Bearer token");
            }

            Map<String, Object> attrs = accessor.getSessionAttributes();
            if (attrs != null) {
                attrs.put("userId", userId);
            }
            accessor.setUser(new StompUserPrincipal(String.valueOf(userId)));
            return message;
        }

        if (accessor.getUser() == null) {
            Long userId = getUserIdFromSession(accessor);
            if (userId == null) {
                userId = getUserIdFromHeaders(accessor);
            }
            if (userId != null) {
                accessor.setUser(new StompUserPrincipal(String.valueOf(userId)));
            }
        }

        return message;
    }

    private Long getUserIdFromHeaders(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null) return null;
        if (!authHeader.startsWith("Bearer ")) return null;
        return jwtService.getUserIdFromToken(authHeader.replace("Bearer ", ""));
    }

    private Long getUserIdFromSession(StompHeaderAccessor accessor) {
        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs == null) return null;
        Object value = attrs.get("userId");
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

    public static class StompUserPrincipal implements Principal {
        private final String name;

        public StompUserPrincipal(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }
    }
}
