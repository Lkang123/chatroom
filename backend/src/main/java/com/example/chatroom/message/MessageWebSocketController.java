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

    public MessageWebSocketController(
            MessageRepository messageRepository,
            ChannelRepository channelRepository,
            ChannelClearStateRepository channelClearStateRepository,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate,
            ChannelAccessService channelAccessService
    ) {
        this.messageRepository = messageRepository;
        this.channelRepository = channelRepository;
        this.channelClearStateRepository = channelClearStateRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.channelAccessService = channelAccessService;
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

        Channel channel = channelRepository.findById(channelId).orElse(null);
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
