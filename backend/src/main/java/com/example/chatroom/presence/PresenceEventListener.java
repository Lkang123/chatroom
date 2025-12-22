package com.example.chatroom.presence;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;

@Component
public class PresenceEventListener {

    private final PresenceService presenceService;

    public PresenceEventListener(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @EventListener
    public void onConnect(SessionConnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        Long userId = resolveUserId(accessor);
        if (userId == null) return;
        presenceService.onConnect(sessionId, userId);
    }

    @EventListener
    public void onConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        Long userId = resolveUserId(accessor);
        if (userId == null) return;
        presenceService.onConnect(sessionId, userId);
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        presenceService.onDisconnect(event.getSessionId());
    }

    private Long resolveUserId(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        Long fromPrincipal = parseUserId(principal);
        if (fromPrincipal != null) return fromPrincipal;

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

    private Long parseUserId(Principal principal) {
        if (principal == null) return null;
        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
