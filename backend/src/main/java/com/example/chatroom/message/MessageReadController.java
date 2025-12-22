package com.example.chatroom.message;

import com.example.chatroom.channel.ChannelAccessService;
import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

@Tag(name = "Message Read Status", description = "消息已读状态相关接口")
@RestController
@RequestMapping("/messages")
public class MessageReadController {

    private final MessageRepository messageRepository;
    private final MessageReadStatusRepository messageReadStatusRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChannelAccessService channelAccessService;

    public MessageReadController(
            MessageRepository messageRepository,
            MessageReadStatusRepository messageReadStatusRepository,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate,
            ChannelAccessService channelAccessService
    ) {
        this.messageRepository = messageRepository;
        this.messageReadStatusRepository = messageReadStatusRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.channelAccessService = channelAccessService;
    }

    @Operation(summary = "标记单条消息为已读")
    @PostMapping("/{messageId}/read")
    public void markMessageAsRead(
            @PathVariable Long messageId,
            Principal principal
    ) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        Long userId = Long.valueOf(principal.getName());

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("消息不存在"));

        channelAccessService.requireCanAccessHttp(message.channelId, userId);

        if (message.author != null && userId.equals(message.author.id)) {
            return;
        }

        if (messageReadStatusRepository.existsByMessageIdAndUserId(messageId, userId)) {
            return;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        MessageReadStatus rs = new MessageReadStatus();
        rs.message = message;
        rs.user = user;
        rs.readAt = Instant.now();
        messageReadStatusRepository.save(rs);

        MessageReadReceiptEvent event = new MessageReadReceiptEvent();
        event.channelId = message.channelId;
        event.messageId = messageId;
        event.readCount = Math.toIntExact(messageReadStatusRepository.countByMessageId(messageId));
        messagingTemplate.convertAndSend("/topic/read/" + message.channelId, event);
    }

    @Operation(summary = "获取消息已读用户列表")
    @GetMapping("/{messageId}/read-by")
    public Map<String, Object> getReadBy(
            @PathVariable Long messageId,
            Principal principal
    ) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        Long userId = Long.valueOf(principal.getName());

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("消息不存在"));
        channelAccessService.requireCanAccessHttp(message.channelId, userId);

        List<MessageReadDto> items = messageReadStatusRepository
                .findWithUserByMessageIdOrderByReadAtAsc(messageId)
                .stream()
                .map(rs -> {
                    MessageReadDto dto = new MessageReadDto();
                    dto.userId = rs.user.id;
                    dto.userName = rs.user.name;
                    dto.avatarUrl = rs.user.avatarUrl != null ? rs.user.avatarUrl : "";
                    dto.avatarSeed = rs.user.avatarSeed != null ? rs.user.avatarSeed : "";
                    dto.readAt = rs.readAt;
                    return dto;
                })
                .toList();

        Map<String, Object> result = new HashMap<>();
        result.put("items", items);
        return result;
    }
}
