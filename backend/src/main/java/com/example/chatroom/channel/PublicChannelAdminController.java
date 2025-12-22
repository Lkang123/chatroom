package com.example.chatroom.channel;

import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Tag(name = "Public Channel Admin", description = "公共频道（广场）管理员治理接口")
@RestController
@RequestMapping("/admin/public-channels")
public class PublicChannelAdminController {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final PublicChannelMuteRepository muteRepository;
    private final com.example.chatroom.message.MessageReportRepository reportRepository;
    private final com.example.chatroom.message.MessageReadStatusRepository readStatusRepository;
    private final com.example.chatroom.message.MessageRepository messageRepository;
    private final com.example.chatroom.message.ChannelClearStateRepository channelClearStateRepository;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    public PublicChannelAdminController(
            ChannelRepository channelRepository,
            UserRepository userRepository,
            PublicChannelMuteRepository muteRepository,
            com.example.chatroom.message.MessageReportRepository reportRepository,
            com.example.chatroom.message.MessageReadStatusRepository readStatusRepository,
            com.example.chatroom.message.MessageRepository messageRepository,
            com.example.chatroom.message.ChannelClearStateRepository channelClearStateRepository,
            org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate
    ) {
        this.channelRepository = channelRepository;
        this.userRepository = userRepository;
        this.muteRepository = muteRepository;
        this.reportRepository = reportRepository;
        this.readStatusRepository = readStatusRepository;
        this.messageRepository = messageRepository;
        this.channelClearStateRepository = channelClearStateRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public static class PublicChannelSettingsDto {
        public Integer slowModeSeconds;
    }

    public static class MuteRequest {
        public Long userId;
        public Integer durationMinutes;
        public String reason;
    }

    @Operation(summary = "获取公共频道设置（慢速模式）")
    @GetMapping("/{channelId}/settings")
    public PublicChannelSettingsDto getSettings(@PathVariable Long channelId, Principal principal) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        PublicChannelSettingsDto dto = new PublicChannelSettingsDto();
        dto.slowModeSeconds = channel.slowModeSeconds == null ? 0 : channel.slowModeSeconds;
        return dto;
    }

    @Operation(summary = "更新公共频道设置（慢速模式）")
    @PutMapping("/{channelId}/settings")
    @Transactional
    public PublicChannelSettingsDto updateSettings(@PathVariable Long channelId, @RequestBody PublicChannelSettingsDto req, Principal principal) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        int next = req == null || req.slowModeSeconds == null ? 0 : Math.max(0, req.slowModeSeconds);
        // Cap to reasonable range for demo.
        if (next > 300) next = 300;
        channel.slowModeSeconds = next;
        channelRepository.save(channel);

        PublicChannelSettingsDto dto = new PublicChannelSettingsDto();
        dto.slowModeSeconds = next;
        return dto;
    }

    @Operation(summary = "禁言用户（公共频道）")
    @PostMapping("/{channelId}/mutes")
    @Transactional
    public void mute(@PathVariable Long channelId, @RequestBody MuteRequest req, Principal principal) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        if (req == null || req.userId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId 不能为空");
        int minutes = req.durationMinutes == null ? 10 : Math.max(1, req.durationMinutes);
        if (minutes > 60 * 24 * 30) minutes = 60 * 24 * 30;

        User target = userRepository.findById(req.userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (target.role == User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不能禁言管理员");
        }

        Instant now = Instant.now();
        Instant mutedUntil = now.plus(Duration.ofMinutes(minutes));

        PublicChannelMute mute = muteRepository.findByChannelIdAndUserId(channelId, req.userId)
                .orElseGet(() -> {
                    PublicChannelMute m = new PublicChannelMute();
                    m.channelId = channelId;
                    m.user = target;
                    return m;
                });
        mute.createdBy = admin;
        mute.createdAt = now;
        mute.mutedUntil = mutedUntil;
        mute.reason = req.reason;
        muteRepository.save(mute);
    }

    @Operation(summary = "解除禁言（公共频道）")
    @DeleteMapping("/{channelId}/mutes/{userId}")
    @Transactional
    public void unmute(@PathVariable Long channelId, @PathVariable Long userId, Principal principal) {
        User admin = requireAdmin(principal);
        requirePublicChannel(channelId);
        muteRepository.findByChannelIdAndUserId(channelId, userId).ifPresent(muteRepository::delete);
    }

    @Operation(summary = "查看当前公共频道禁言列表（仅未过期）")
    @GetMapping("/{channelId}/mutes")
    public Map<String, Object> listMutes(@PathVariable Long channelId, Principal principal) {
        User admin = requireAdmin(principal);
        requirePublicChannel(channelId);
        List<PublicChannelMute> mutes = muteRepository.findActiveByChannelId(channelId, Instant.now());
        List<Map<String, Object>> items = mutes.stream()
                .map(m -> {
                    java.util.Map<String, Object> item = new java.util.HashMap<>();
                    item.put("id", m.id);
                    item.put("userId", m.user.id);
                    item.put("userName", m.user.name);
                    item.put("avatarUrl", m.user.avatarUrl == null ? "" : m.user.avatarUrl);
                    item.put("avatarSeed", m.user.avatarSeed == null ? "" : m.user.avatarSeed);
                    item.put("mutedUntil", m.mutedUntil);
                    item.put("reason", m.reason == null ? "" : m.reason);
                    return item;
                })
                .toList();
        return Map.of("items", items);
    }

    @Operation(summary = "解散（删除）公共频道（仅管理员）")
    @DeleteMapping("/{channelId}")
    @Transactional
    public void deletePublicChannel(@PathVariable Long channelId, Principal principal) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        // 清理治理数据
        muteRepository.deleteByChannelId(channelId);
        reportRepository.deleteByChannelId(channelId);

        // 清理消息（包含已读状态）
        readStatusRepository.deleteByChannelId(channelId);
        messageRepository.deleteByChannelId(channelId);

        // 清理清空/隐藏状态（理论上公共频道不需要，但做一次兜底）
        channelClearStateRepository.deleteByChannelId(channelId);

        channelRepository.delete(channel);
    }

    public static class AnnouncementRequest {
        public String content;
        public Boolean pin;
    }

    @Operation(summary = "发布公共频道公告/通知（仅管理员，可选自动置顶）")
    @PostMapping("/{channelId}/announcements")
    @Transactional
    public com.example.chatroom.message.MessageDto publishAnnouncement(
            @PathVariable Long channelId,
            @RequestBody AnnouncementRequest req,
            Principal principal
    ) {
        User admin = requireAdmin(principal);
        Channel channel = requirePublicChannel(channelId);

        String content = req == null || req.content == null ? "" : req.content.trim();
        if (content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "公告内容不能为空");
        }

        com.example.chatroom.message.Message msg = new com.example.chatroom.message.Message();
        msg.channelId = channelId;
        msg.author = admin;
        msg.content = content;
        msg.createdAt = Instant.now();
        msg.announcement = true;

        // 公告默认且始终置顶：前端将公告展示在侧边栏（吸顶），不混入聊天消息流。
        msg.pinnedAt = msg.createdAt;
        msg.pinnedBy = admin;

        com.example.chatroom.message.Message saved = messageRepository.save(msg);
        com.example.chatroom.message.MessageDto dto = com.example.chatroom.message.MessageDto.from(saved);
        messagingTemplate.convertAndSend("/topic/channel/" + channelId, dto);
        return dto;
    }

    @Operation(summary = "删除公共频道置顶通知（仅管理员）")
    @DeleteMapping("/{channelId}/announcements/{messageId}")
    @Transactional
    public void deleteAnnouncement(
            @PathVariable Long channelId,
            @PathVariable Long messageId,
            Principal principal
    ) {
        User admin = requireAdmin(principal);
        requirePublicChannel(channelId);

        com.example.chatroom.message.Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "通知不存在"));
        if (!channelId.equals(msg.channelId) || !Boolean.TRUE.equals(msg.announcement)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "通知不存在");
        }

        // Bulk delete avoids JPA cascade pitfalls when using delete-by-query elsewhere.
        readStatusRepository.deleteByMessageId(messageId);
        messageRepository.deleteById(messageId);

        messagingTemplate.convertAndSend(
                "/topic/channel/" + channelId,
                Map.of(
                        "channelId", channelId,
                        "id", messageId,
                        "announcement", true,
                        "deleted", true
                )
        );
    }

    private User requireAdmin(Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        Long userId;
        try {
            userId = Long.valueOf(principal.getName());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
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
