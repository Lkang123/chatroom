package com.example.chatroom.message;

import com.example.chatroom.channel.ChannelAccessService;
import com.example.chatroom.channel.ChannelRepository;
import com.example.chatroom.channel.Channel;
import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;
import java.time.Instant;
import java.util.Map;

@Tag(name = "WebSocket", description = "WebSocket 消息推送与打字指示器")
@Controller
public class MessageWebSocketController {

    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final ChannelClearStateRepository channelClearStateRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChannelAccessService channelAccessService;
    private final com.example.chatroom.channel.PublicChannelMuteRepository muteRepository;

    public MessageWebSocketController(
            MessageRepository messageRepository,
            ChannelRepository channelRepository,
            ChannelClearStateRepository channelClearStateRepository,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate,
            ChannelAccessService channelAccessService,
            com.example.chatroom.channel.PublicChannelMuteRepository muteRepository
    ) {
        this.messageRepository = messageRepository;
        this.channelRepository = channelRepository;
        this.channelClearStateRepository = channelClearStateRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.channelAccessService = channelAccessService;
        this.muteRepository = muteRepository;
    }

    public static class ChatMessageRequest {
        public String content;
        public String tempId;
        public Long replyToMessageId;
    }

    public static class TypingRequest {
        public Boolean isTyping;
    }

    public static class TypingEvent {
        public Long channelId;
        public Long userId;
        public String userName;
        public Boolean isTyping;
    }

    @MessageMapping("/chat/{channelId}")
    @Transactional
    public void sendChatMessage(
            @DestinationVariable Long channelId,
            ChatMessageRequest req,
            Principal principal,
            @Header(name = "simpSessionAttributes", required = false) Map<String, Object> sessionAttrs
    ) {
        Long userId = resolveUserId(principal, sessionAttrs);
        if (userId == null) return;
        channelAccessService.requireCanAccessWs(channelId, userId);
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        Channel channel = channelRepository.findById(channelId).orElse(null);
        if (channel == null) throw new IllegalArgumentException("频道不存在");
        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        boolean isPublic = v == Channel.Visibility.PUBLIC && "text".equalsIgnoreCase(channel.type);
        if (isPublic) {
            java.time.Instant now = java.time.Instant.now();
            // mute check
            if (muteRepository.findActiveByChannelIdAndUserId(channelId, userId, now).isPresent()) {
                throw new IllegalArgumentException("你已被该频道禁言");
            }
            // slow mode check
            int slow = channel.slowModeSeconds == null ? 0 : Math.max(0, channel.slowModeSeconds);
            if (slow > 0) {
                org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(0, 1);
                java.util.List<Message> recent = messageRepository.findRecentByChannelIdAndAuthorId(channelId, userId, p);
                if (!recent.isEmpty() && recent.get(0).createdAt != null) {
                    long seconds = java.time.Duration.between(recent.get(0).createdAt, now).getSeconds();
                    if (seconds < slow) {
                        long wait = slow - seconds;
                        throw new IllegalArgumentException("发言过快，请等待 " + wait + " 秒");
                    }
                }
            }
        }

        Message message = new Message();
        message.channelId = channelId;
        message.author = author;
        message.content = req == null ? null : req.content;
        message.replyToMessageId = null;
        message.createdAt = Instant.now();

        if (message.content == null || message.content.isBlank()) {
            return;
        }

        if (req != null && req.replyToMessageId != null) {
            Message replied = messageRepository.findById(req.replyToMessageId).orElse(null);
            if (replied != null && replied.channelId != null && replied.channelId.equals(channelId)) {
                message.replyToMessageId = req.replyToMessageId;
            }
        }

        Message saved = messageRepository.save(message);

        if (channel != null && "dm".equalsIgnoreCase(channel.type)) {
            // 有新消息时让被隐藏的 DM 自动恢复显示（双方均可）。
            channelClearStateRepository.clearHiddenAtForChannel(channelId);
        }

        MessageDto dto = MessageDto.from(saved, req.tempId);
        if (saved.replyToMessageId != null) {
            Message replied = messageRepository.findById(saved.replyToMessageId).orElse(null);
            if (replied != null && replied.channelId != null && replied.channelId.equals(channelId)) {
                // author 需要在 DTO 中使用
                replied = messageRepository.findByIdInWithAuthor(java.util.List.of(replied.id)).stream().findFirst().orElse(replied);
            } else {
                replied = null;
            }
            MessageDto.attachReplyTo(dto, saved.replyToMessageId, replied);
        }
        messagingTemplate.convertAndSend("/topic/channel/" + channelId, dto);
    }

    @org.springframework.messaging.handler.annotation.MessageExceptionHandler
    public void handleWsException(
            Exception ex,
            Principal principal,
            @Header(name = "simpSessionAttributes", required = false) Map<String, Object> sessionAttrs
    ) {
        Long userId = resolveUserId(principal, sessionAttrs);
        if (userId == null) return;
        String message = ex == null ? "发送失败" : (ex.getMessage() == null ? "发送失败" : ex.getMessage());
        messagingTemplate.convertAndSendToUser(String.valueOf(userId), "/queue/errors", java.util.Map.of("message", message));
    }

    @MessageMapping("/typing/{channelId}")
    public void typing(
            @DestinationVariable Long channelId,
            TypingRequest req,
            Principal principal,
            @Header(name = "simpSessionAttributes", required = false) Map<String, Object> sessionAttrs
    ) {
        Long userId = resolveUserId(principal, sessionAttrs);
        if (userId == null) return;
        channelAccessService.requireCanAccessWs(channelId, userId);
        User user = userRepository.findById(userId)
                .orElse(null);
        if (user == null) return;

        TypingEvent event = new TypingEvent();
        event.channelId = channelId;
        event.userId = userId;
        event.userName = user.name;
        event.isTyping = req != null && Boolean.TRUE.equals(req.isTyping);

        messagingTemplate.convertAndSend("/topic/typing/" + channelId, event);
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
}
