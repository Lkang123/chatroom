package com.example.chatroom.presence;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class PresenceWebSocketController {

    private final PresenceService presenceService;

    public PresenceWebSocketController(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @MessageMapping("/presence/ping")
    public void ping(Principal principal) {
        if (principal == null) return;
        try {
            presenceService.touch(Long.valueOf(principal.getName()));
        } catch (NumberFormatException ignored) {
            // ignore
        }
    }
}

