package com.example.chatroom.message;

import com.example.chatroom.channel.Channel;
import com.example.chatroom.channel.ChannelAccessService;
import com.example.chatroom.channel.ChannelRepository;
import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Tag(name = "Moderation", description = "公共频道广场治理：置顶/撤回/举报")
@RestController
public class MessageModerationController {

    private final MessageRepository messageRepository;
    private final MessageReportRepository reportRepository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ChannelAccessService channelAccessService;
    private final SimpMessagingTemplate messagingTemplate;

    public MessageModerationController(
            MessageRepository messageRepository,
            MessageReportRepository reportRepository,
            ChannelRepository channelRepository,
            UserRepository userRepository,
            ChannelAccessService channelAccessService,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messageRepository = messageRepository;
        this.reportRepository = reportRepository;
        this.channelRepository = channelRepository;
        this.userRepository = userRepository;
        this.channelAccessService = channelAccessService;
        this.messagingTemplate = messagingTemplate;
    }

    public static class RevokeRequest {
        public String reason;
    }

    public static class ReportRequest {
        public String reason;
    }

    @Operation(summary = "获取频道置顶消息（所有可访问者）")
    @GetMapping("/channels/{channelId}/pinned-messages")
    public Map<String, Object> getPinnedMessages(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);
        channelAccessService.requireCanAccessHttp(channelId, userId);
        List<Message> pinned = messageRepository.findPinnedByChannelId(channelId);
        List<MessageDto> items = pinned.stream().map(MessageDto::from).toList();
        return Map.of("items", items);
    }

    @Operation(summary = "置顶消息（仅公共频道管理员）")
    @PostMapping("/admin/channels/{channelId}/pins/{messageId}")
    @Transactional
    public void pin(@PathVariable Long channelId, @PathVariable Long messageId, Principal principal) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "消息不存在"));
        if (!channelId.equals(msg.channelId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "消息不属于该频道");
        }

        Instant now = Instant.now();
        msg.pinnedAt = now;
        msg.pinnedBy = admin;
        messageRepository.save(msg);

        messagingTemplate.convertAndSend("/topic/channel/" + channelId, MessageDto.from(msg));
    }

    @Operation(summary = "取消置顶（仅公共频道管理员）")
    @DeleteMapping("/admin/channels/{channelId}/pins/{messageId}")
    @Transactional
    public void unpin(@PathVariable Long channelId, @PathVariable Long messageId, Principal principal) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "消息不存在"));
        if (!channelId.equals(msg.channelId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "消息不属于该频道");
        }

        msg.pinnedAt = null;
        msg.pinnedBy = null;
        messageRepository.save(msg);
        messagingTemplate.convertAndSend("/topic/channel/" + channelId, MessageDto.from(msg));
    }

    @Operation(summary = "管理员撤回消息（仅公共频道管理员）")
    @PostMapping("/admin/messages/{messageId}/revoke")
    @Transactional
    public void revoke(@PathVariable Long messageId, @RequestBody RevokeRequest req, Principal principal) {
        User admin = requireAdmin(principal);
        Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "消息不存在"));
        requirePublicChannel(msg.channelId);

        if (msg.revokedAt != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "消息已撤回");
        }

        msg.revokedAt = Instant.now();
        msg.revokedBy = admin;
        msg.revokedReason = req == null ? null : req.reason;
        // Keep message record for reply/thread; replace content.
        msg.content = "（该消息已被管理员撤回）";
        msg.editedAt = msg.revokedAt;
        messageRepository.save(msg);

        messagingTemplate.convertAndSend("/topic/channel/" + msg.channelId, MessageDto.from(msg));
    }

    @Operation(summary = "举报消息（公共频道）")
    @PostMapping("/messages/{messageId}/reports")
    @Transactional
    public void report(@PathVariable Long messageId, @RequestBody ReportRequest req, Principal principal) {
        Long userId = requireUserId(principal);
        Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "消息不存在"));
        Channel channel = requirePublicChannel(msg.channelId);
        channelAccessService.requireCanAccessHttp(msg.channelId, userId);

        if (msg.author != null && userId.equals(msg.author.id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不能举报自己的消息");
        }

        if (reportRepository.findOpenByMessageIdAndReporter(messageId, userId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "已举报过该消息");
        }

        User reporter = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        String reason = req == null ? null : req.reason;
        if (reason == null || reason.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写举报原因");
        }

        MessageReport report = new MessageReport();
        report.channelId = msg.channelId;
        report.messageId = msg.id;
        report.reportedBy = reporter;
        report.reason = reason.trim();
        reportRepository.save(report);
    }

    @Operation(summary = "管理员查看未处理举报（可选按 channelId 过滤）")
    @GetMapping("/admin/message-reports")
    public Map<String, Object> listOpenReports(
            @RequestParam(required = false) Long channelId,
            Principal principal
    ) {
        User admin = requireAdmin(principal);
        List<MessageReport> reports = channelId == null
                ? reportRepository.findAllOpen()
                : reportRepository.findOpenByChannelId(channelId);

        // Map message id -> message preview
        List<Long> messageIds = reports.stream().map(r -> r.messageId).distinct().toList();
        Map<Long, Message> msgMap = messageIds.isEmpty()
                ? Map.of()
                : messageRepository.findByIdInWithAuthor(messageIds).stream()
                .collect(Collectors.toMap(m -> m.id, Function.identity(), (a, b) -> a));

        List<Map<String, Object>> items = reports.stream()
                .map(r -> {
                    Message msg = msgMap.get(r.messageId);
                    String authorName = msg != null && msg.author != null ? msg.author.name : "";
                    String contentPreview = msg != null ? preview(msg.content) : "";
                    java.util.Map<String, Object> item = new java.util.HashMap<>();
                    item.put("id", r.id);
                    item.put("channelId", r.channelId);
                    item.put("messageId", r.messageId);
                    item.put("messagePreview", contentPreview);
                    item.put("authorName", authorName);
                    item.put("reportedByUserId", r.reportedBy.id);
                    item.put("reportedByUserName", r.reportedBy.name);
                    item.put("reason", r.reason == null ? "" : r.reason);
                    item.put("createdAt", r.createdAt);
                    return item;
                })
                .toList();
        return Map.of("items", items);
    }

    public static class ResolveReportRequest {
        public String note;
    }

    @Operation(summary = "管理员处理举报：标记为已处理")
    @PostMapping("/admin/message-reports/{reportId}/resolve")
    @Transactional
    public void resolve(@PathVariable Long reportId, @RequestBody ResolveReportRequest req, Principal principal) {
        User admin = requireAdmin(principal);
        MessageReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "举报不存在"));
        if (report.status == MessageReport.Status.RESOLVED) return;
        report.status = MessageReport.Status.RESOLVED;
        report.resolvedAt = Instant.now();
        report.resolvedBy = admin;
        report.resolutionNote = req == null ? null : req.note;
        reportRepository.save(report);
    }

    private String preview(String content) {
        if (content == null) return "";
        String t = content.strip();
        if (t.isEmpty()) return "";
        int newline = t.indexOf('\n');
        String first = newline >= 0 ? t.substring(0, newline) : t;
        if (first.length() <= 60) return first;
        return first.substring(0, 60) + "…";
    }

    private Long requireUserId(Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
    }

    private User requireAdmin(Principal principal) {
        Long userId = requireUserId(principal);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));
        if (user.role != User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员可操作");
        }
        return user;
    }

    private Channel requirePublicChannel(Long channelId) {
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (v != Channel.Visibility.PUBLIC) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅公共频道支持该操作");
        }
        if (!"text".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅文本频道支持该操作");
        }
        return channel;
    }
}
