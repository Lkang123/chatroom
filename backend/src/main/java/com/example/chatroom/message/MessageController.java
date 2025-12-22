package com.example.chatroom.message;

import com.example.chatroom.channel.ChannelAccessService;
import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Tag(name = "Messages", description = "消息相关接口")
@RestController
@RequestMapping("/channels")
public class MessageController {

    private final MessageRepository messageRepository;
    private final MessageReadStatusRepository messageReadStatusRepository;
    private final ChannelClearStateRepository channelClearStateRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChannelAccessService channelAccessService;

    public MessageController(
            MessageRepository messageRepository,
            MessageReadStatusRepository messageReadStatusRepository,
            ChannelClearStateRepository channelClearStateRepository,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate,
            ChannelAccessService channelAccessService
    ) {
        this.messageRepository = messageRepository;
        this.messageReadStatusRepository = messageReadStatusRepository;
        this.channelClearStateRepository = channelClearStateRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.channelAccessService = channelAccessService;
    }

    @Operation(summary = "分页获取频道消息（按时间倒序）")
    @GetMapping("/{channelId}/messages")
    public Map<String, Object> listMessages(
            @PathVariable Long channelId,
            @RequestParam(defaultValue = "50") int limit,
            Principal principal
    ) {
        if (principal == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED, "未登录");
        }
        Long currentUserId = Long.valueOf(principal.getName());
        channelAccessService.requireCanAccessHttp(channelId, currentUserId);

        Pageable pageable = PageRequest.of(0, limit);
        java.time.Instant clearedAt = channelClearStateRepository.findClearedAt(channelId, currentUserId);
        Page<Message> page = clearedAt == null
                ? messageRepository.findByChannelIdOrderByCreatedAtDesc(channelId, pageable)
                : messageRepository.findByChannelIdAfterOrderByCreatedAtDesc(channelId, clearedAt, pageable);

        List<Long> messageIds = page.getContent().stream().map(m -> m.id).toList();
        Map<Long, Integer> readCountByMessageId = messageIds.isEmpty()
                ? Map.of()
                : messageReadStatusRepository.countByMessageIds(messageIds).stream()
                .filter(r -> r != null && r.length >= 2)
                .collect(Collectors.toMap(
                        r -> (Long) r[0],
                        r -> ((Number) r[1]).intValue(),
                        (a, b) -> a
                ));

        Set<Long> readByMe = messageIds.isEmpty()
                ? Set.of()
                : new HashSet<>(messageReadStatusRepository.findReadMessageIdsByUser(currentUserId, messageIds));

        List<Long> replyIds = page.getContent().stream()
                .map(m -> m.replyToMessageId)
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        Map<Long, Message> replyMap = replyIds.isEmpty()
                ? Map.of()
                : messageRepository.findByIdInWithAuthor(replyIds).stream()
                .filter(m -> m != null && m.channelId != null && m.channelId.equals(channelId))
                .filter(m -> clearedAt == null || (m.createdAt != null && m.createdAt.isAfter(clearedAt)))
                .collect(Collectors.toMap(m -> m.id, Function.identity()));

        Long finalCurrentUserId = currentUserId;
        List<MessageDto> items = page.getContent()
                .stream()
                .map(m -> {
                    MessageDto dto = MessageDto.from(m);
                    Long replyId = m.replyToMessageId;
                    MessageDto.attachReplyTo(dto, replyId, replyId == null ? null : replyMap.get(replyId));
                    dto.readCount = readCountByMessageId.getOrDefault(m.id, 0);
                    dto.isReadByMe = finalCurrentUserId != null && readByMe.contains(m.id);
                    return dto;
                })
                .toList();

        Map<String, Object> result = new HashMap<>();
        result.put("items", items);
        result.put("hasMore", page.hasNext());
        return result;
    }

    public static class MarkReadRequest {
        public List<Long> messageIds;
    }

    @Operation(summary = "批量标记频道内消息为已读")
    @PostMapping("/{channelId}/messages/mark-read")
    public void markMessagesAsRead(
            @PathVariable Long channelId,
            @RequestBody MarkReadRequest req,
            Principal principal
    ) {
        if (req == null || req.messageIds == null || req.messageIds.isEmpty()) {
            return;
        }

        if (principal == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED, "未登录");
        }
        Long userId = Long.valueOf(principal.getName());
        channelAccessService.requireCanAccessHttp(channelId, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        List<Message> messages = messageRepository.findByIdInAndChannelId(req.messageIds, channelId);
        if (messages.isEmpty()) {
            return;
        }

        List<Long> ids = messages.stream().map(m -> m.id).toList();
        Set<Long> alreadyRead = ids.isEmpty()
                ? Set.of()
                : new HashSet<>(messageReadStatusRepository.findReadMessageIdsByUser(userId, ids));

        List<MessageReadStatus> toSave = messages.stream()
                .filter(m -> m.author == null || !userId.equals(m.author.id))
                .filter(m -> !alreadyRead.contains(m.id))
                .map(m -> {
                    MessageReadStatus rs = new MessageReadStatus();
                    rs.message = m;
                    rs.user = user;
                    rs.readAt = Instant.now();
                    return rs;
                })
                .toList();

        if (!toSave.isEmpty()) {
            messageReadStatusRepository.saveAll(toSave);

            Set<Long> messageIds = toSave.stream().map(rs -> rs.message.id).collect(Collectors.toSet());
            messageIds.forEach(messageId -> {
                MessageReadReceiptEvent event = new MessageReadReceiptEvent();
                event.channelId = channelId;
                event.messageId = messageId;
                event.readCount = Math.toIntExact(messageReadStatusRepository.countByMessageId(messageId));
                messagingTemplate.convertAndSend("/topic/read/" + channelId, event);
            });
        }
    }

}
