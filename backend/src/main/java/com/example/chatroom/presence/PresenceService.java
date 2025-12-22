package com.example.chatroom.presence;

import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class PresenceService {

    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    private final ConcurrentHashMap<String, Long> sessionToUser = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, AtomicInteger> userSessionCounts = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Instant> lastSeenByUser = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Instant> pendingOfflineByUser = new ConcurrentHashMap<>();

    // If no heartbeat / activity within TTL, treat as offline (network drop / zombie session).
    private static final Duration OFFLINE_TTL = Duration.ofSeconds(75);
    // Grace period to avoid flicker on page refresh / quick reconnect.
    private static final Duration OFFLINE_GRACE = Duration.ofSeconds(4);

    public PresenceService(UserRepository userRepository, SimpMessagingTemplate messagingTemplate) {
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public void onConnect(String sessionId, Long userId) {
        if (sessionId == null || sessionId.isBlank() || userId == null) return;

        // Avoid double-counting if reconnected with same session id.
        Long prev = sessionToUser.put(sessionId, userId);
        if (prev != null && prev.equals(userId)) {
            touch(userId);
            return;
        }

        userSessionCounts.computeIfAbsent(userId, k -> new AtomicInteger(0)).incrementAndGet();
        pendingOfflineByUser.remove(userId);
        touch(userId);
        ensureStatus(userId, User.Status.ONLINE);
    }

    public void onDisconnect(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) return;
        Long userId = sessionToUser.remove(sessionId);
        if (userId == null) return;

        AtomicInteger count = userSessionCounts.get(userId);
        if (count == null) {
            // Unknown count: delay OFFLINE to avoid flicker
            pendingOfflineByUser.put(userId, Instant.now().plus(OFFLINE_GRACE));
            touch(userId);
            return;
        }

        int next = Math.max(0, count.decrementAndGet());
        if (next == 0) {
            userSessionCounts.remove(userId);
            // Do not mark OFFLINE immediately; give a short grace for refresh / reconnect.
            pendingOfflineByUser.put(userId, Instant.now().plus(OFFLINE_GRACE));
            touch(userId);
        } else {
            touch(userId);
        }
    }

    public void touch(Long userId) {
        if (userId == null) return;
        lastSeenByUser.put(userId, Instant.now());
    }

    public void sweepExpired() {
        Instant now = Instant.now();

        // Grace-offline sweep: after grace window, if still no active sessions => offline.
        for (Map.Entry<Long, Instant> e : pendingOfflineByUser.entrySet()) {
            Long userId = e.getKey();
            Instant deadline = e.getValue();
            if (userId == null || deadline == null) continue;
            if (now.isBefore(deadline)) continue;
            AtomicInteger count = userSessionCounts.get(userId);
            int c = count == null ? 0 : count.get();
            if (c > 0) {
                pendingOfflineByUser.remove(userId);
                continue;
            }
            pendingOfflineByUser.remove(userId);
            lastSeenByUser.remove(userId);
            ensureStatus(userId, User.Status.OFFLINE);
        }

        for (Map.Entry<Long, Instant> e : lastSeenByUser.entrySet()) {
            Long userId = e.getKey();
            Instant last = e.getValue();
            if (last == null) continue;
            if (Duration.between(last, now).compareTo(OFFLINE_TTL) <= 0) continue;

            // Expired: drop all sessions for this user (best-effort) and mark offline.
            sessionToUser.entrySet().removeIf(se -> userId.equals(se.getValue()));
            userSessionCounts.remove(userId);
            lastSeenByUser.remove(userId);
            pendingOfflineByUser.remove(userId);
            ensureStatus(userId, User.Status.OFFLINE);
        }
    }

    private void ensureStatus(Long userId, User.Status next) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;
        User.Status current = user.status == null ? User.Status.OFFLINE : user.status;
        if (current == next) return;
        user.status = next;
        userRepository.save(user);
        messagingTemplate.convertAndSend("/topic/presence", Map.of(
                "userId", user.id,
                "status", next.name(),
                "at", Instant.now().toString()
        ));
    }
}
