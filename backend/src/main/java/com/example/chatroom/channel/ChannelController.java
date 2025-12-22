package com.example.chatroom.channel;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.example.chatroom.message.ChannelClearState;
import com.example.chatroom.message.ChannelClearStateRepository;
import com.example.chatroom.message.Message;
import com.example.chatroom.message.MessageRepository;
import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Tag(name = "Channels", description = "频道相关接口")
@RestController
@RequestMapping("/channels")
public class ChannelController {

    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final UserRepository userRepository;
    private final ChannelInviteRepository inviteRepository;
    private final ChannelInviteUsageRepository inviteUsageRepository;
    private final InviteCodeGenerator inviteCodeGenerator;
    private final MessageRepository messageRepository;
    private final ChannelClearStateRepository channelClearStateRepository;

    public ChannelController(
            ChannelRepository channelRepository,
            ChannelMemberRepository channelMemberRepository,
            UserRepository userRepository,
            ChannelInviteRepository inviteRepository,
            ChannelInviteUsageRepository inviteUsageRepository,
            InviteCodeGenerator inviteCodeGenerator,
            MessageRepository messageRepository,
            ChannelClearStateRepository channelClearStateRepository
    ) {
        this.channelRepository = channelRepository;
        this.channelMemberRepository = channelMemberRepository;
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.inviteUsageRepository = inviteUsageRepository;
        this.inviteCodeGenerator = inviteCodeGenerator;
        this.messageRepository = messageRepository;
        this.channelClearStateRepository = channelClearStateRepository;
    }

    @Operation(summary = "获取频道列表")
    @GetMapping
    public List<ChannelDto> listChannels(Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        Long userId = Long.valueOf(principal.getName());

        List<Channel> publicChannels = channelRepository.findAllPublic();
        List<Channel> privateChannels = channelRepository.findAllPrivateForUser(userId);

        List<Channel> channels = new java.util.ArrayList<>();
        channels.addAll(publicChannels);
        channels.addAll(privateChannels);

        return channels.stream()
                .distinct()
                .map(c -> toDtoForUser(c, userId))
                .toList();
    }

    public static class CreateChannelRequest {
        public String name;
        public String topic;
        public String visibility; // PUBLIC | PRIVATE
        public List<Long> memberIds;
    }

    private static final int DEFAULT_INVITE_EXPIRES_DAYS = 7;

    @Operation(summary = "创建频道/私密房间")
    @PostMapping
    public ChannelDto createChannel(@RequestBody CreateChannelRequest req, Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        Long userId = Long.valueOf(principal.getName());
        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        Channel.Visibility visibility = parseVisibility(req == null ? null : req.visibility);
        if (visibility == null) visibility = Channel.Visibility.PRIVATE;

        if (visibility == Channel.Visibility.PUBLIC) {
            if (currentUser.role != User.Role.ADMIN) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有管理员可以创建公共频道");
            }
            String name = Optional.ofNullable(req.name).map(String::trim).orElse("");
            if (name.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "频道名称不能为空");

            Channel channel = new Channel();
            channel.name = name;
            channel.type = "text";
            channel.visibility = Channel.Visibility.PUBLIC;
            channel.topic = req.topic;
            channel.createdBy = currentUser;
            channel = channelRepository.save(channel);
            return toDtoForUser(channel, userId);
        }

        List<Long> memberIds = req == null || req.memberIds == null ? List.of() : req.memberIds;
        Set<Long> uniqueMemberIds = memberIds.stream()
                .filter(Objects::nonNull)
                .filter(id -> !id.equals(userId))
                .collect(Collectors.toSet());

        List<User> invitedUsers = uniqueMemberIds.isEmpty()
                ? List.of()
                : userRepository.findAllById(uniqueMemberIds);

        String finalName = Optional.ofNullable(req == null ? null : req.name)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .orElseGet(() -> generateDefaultRoomName(invitedUsers));

        Channel channel = new Channel();
        channel.name = finalName;
        channel.type = "text";
        channel.visibility = Channel.Visibility.PRIVATE;
        channel.topic = req == null ? null : req.topic;
        channel.createdBy = currentUser;
        channel = channelRepository.save(channel);

        ensureMember(channel, currentUser, ChannelMember.Role.OWNER);
        for (User invited : invitedUsers) {
            ensureMember(channel, invited, ChannelMember.Role.MEMBER);
        }

        // 每个私密房间创建时默认生成一个有效邀请码，避免“越生成越多”。
        createOrReplaceInvite(channel, currentUser, DEFAULT_INVITE_EXPIRES_DAYS);

        return toDtoForUser(channel, userId);
    }

    public static class CreateDmRequest {
        public Long peerUserId;
    }

    public static class UpdateTopicRequest {
        public String topic;
    }

    @Operation(summary = "更新频道介绍（topic）")
    @PutMapping("/{channelId}/topic")
    @Transactional
    public ChannelDto updateTopic(@PathVariable Long channelId, @RequestBody UpdateTopicRequest req, Principal principal) {
        Long userId = requireUserId(principal);
        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));

        if ("dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DM 不支持编辑介绍");
        }

        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (v == Channel.Visibility.PUBLIC) {
            if (currentUser.role != User.Role.ADMIN) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员可编辑公共频道介绍");
            }
        } else {
            ensureCanManageMembers(channel, userId);
        }

        String topic = req == null || req.topic == null ? "" : req.topic.trim();
        channel.topic = topic.isBlank() ? null : topic;
        channelRepository.save(channel);
        return toDtoForUser(channel, userId);
    }

    @Operation(summary = "创建或复用 DM")
    @PostMapping("/dm")
    public ChannelDto createOrGetDm(@RequestBody CreateDmRequest req, Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        Long userId = Long.valueOf(principal.getName());
        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        if (req == null || req.peerUserId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "peerUserId 不能为空");
        }
        if (req.peerUserId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不能与自己创建 DM");
        }

        User peer = userRepository.findById(req.peerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));

        String uniqueKey = dmKey(userId, peer.id);
        Channel channel = channelRepository.findByUniqueKey(uniqueKey).orElse(null);
        if (channel == null) {
            channel = new Channel();
            channel.name = "dm";
            channel.type = "dm";
            channel.visibility = Channel.Visibility.PRIVATE;
            channel.uniqueKey = uniqueKey;
            channel.createdBy = currentUser;
            channel = channelRepository.save(channel);
        }

        ensureMember(channel, currentUser, ChannelMember.Role.OWNER);
        ensureMember(channel, peer, ChannelMember.Role.MEMBER);

        return toDtoForUser(channel, userId);
    }

    @Operation(summary = "清空 DM 对话（仅清空自己看到的消息）")
    @PostMapping("/{channelId}/dm/clear")
    @Transactional
    public void clearDmConversation(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanAccess(channel, userId);
        if (!"dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅 DM 支持清空对话");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        ChannelClearState state = channelClearStateRepository
                .findByChannelIdAndUser_Id(channelId, userId)
                .orElseGet(() -> {
                    ChannelClearState s = new ChannelClearState();
                    s.channelId = channelId;
                    s.user = user;
                    return s;
                });
        state.clearedAt = java.time.Instant.now();
        channelClearStateRepository.save(state);
    }

    @Operation(summary = "删除/隐藏 DM 对话框（仅影响自己）")
    @PostMapping("/{channelId}/dm/hide")
    @Transactional
    public void hideDmConversation(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanAccess(channel, userId);
        if (!"dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅 DM 支持删除对话框");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        ChannelClearState state = channelClearStateRepository
                .findByChannelIdAndUser_Id(channelId, userId)
                .orElseGet(() -> {
                    ChannelClearState s = new ChannelClearState();
                    s.channelId = channelId;
                    s.user = user;
                    return s;
                });
        java.time.Instant now = java.time.Instant.now();
        // 删除对话框通常也意味着不再看到历史，因此同时设置 clearedAt。
        state.clearedAt = now;
        state.hiddenAt = now;
        channelClearStateRepository.save(state);
    }

    @Operation(summary = "获取频道成员（仅私密房间/DM）")
    @GetMapping("/{channelId}/members")
    public Map<String, Object> listMembers(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanAccess(channel, userId);

        List<Map<String, Object>> items;
        Channel.Visibility visibility = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (visibility == Channel.Visibility.PUBLIC) {
            items = userRepository.findAll().stream()
                    .map(u -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("userId", u.id);
                        m.put("userName", u.name);
                        m.put("avatarUrl", u.avatarUrl != null ? u.avatarUrl : "");
                        m.put("avatarSeed", u.avatarSeed != null ? u.avatarSeed : "");
                        m.put("title", u.title != null ? u.title : "");
                        m.put("role", "MEMBER");
                        m.put("status", u.status != null ? u.status.name() : "OFFLINE");
                        return m;
                    })
                    .toList();
        } else {
            items = channelMemberRepository.findWithUserByChannelId(channelId).stream()
                    .map(cm -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("userId", cm.user.id);
                        m.put("userName", cm.user.name);
                        m.put("avatarUrl", cm.user.avatarUrl != null ? cm.user.avatarUrl : "");
                        m.put("avatarSeed", cm.user.avatarSeed != null ? cm.user.avatarSeed : "");
                        m.put("title", cm.user.title != null ? cm.user.title : "");
                        m.put("role", cm.role.name());
                        m.put("status", cm.user.status != null ? cm.user.status.name() : "OFFLINE");
                        return m;
                    })
                    .toList();
        }

        return Map.of("items", items);
    }

    @Operation(summary = "获取我的未读消息数")
    @GetMapping("/unread-counts")
    public Map<String, Object> getUnreadCounts(Principal principal) {
        Long userId = requireUserId(principal);
        List<ChannelMember> memberships = channelMemberRepository.findByUser_Id(userId);

        List<Map<String, Object>> items = memberships.stream()
                .map(cm -> {
                    Long channelId = cm.channel.id;
                    Instant clearedAt = channelClearStateRepository.findClearedAt(channelId, userId);
                    long count = clearedAt == null
                            ? messageRepository.countUnreadForUserNoClear(channelId, userId)
                            : messageRepository.countUnreadForUser(channelId, userId, clearedAt);
                    Map<String, Object> m = new HashMap<>();
                    m.put("channelId", channelId);
                    m.put("unreadCount", count);
                    return m;
                })
                .toList();

        int total = items.stream()
                .mapToInt(i -> ((Number) i.get("unreadCount")).intValue())
                .sum();

        Map<String, Object> result = new HashMap<>();
        result.put("items", items);
        result.put("total", total);
        return result;
    }

    public static class AddMembersRequest {
        public List<Long> userIds;
    }

    @Operation(summary = "邀请成员（仅私密房间/DM）")
    @PostMapping("/{channelId}/members")
    public void addMembers(@PathVariable Long channelId, @RequestBody AddMembersRequest req, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanManageMembers(channel, userId);
        if ("dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DM 不支持邀请更多成员");
        }

        if (req == null || req.userIds == null || req.userIds.isEmpty()) return;
        Set<Long> ids = req.userIds.stream().filter(Objects::nonNull).filter(id -> !id.equals(userId)).collect(Collectors.toSet());
        if (ids.isEmpty()) return;

        List<User> users = userRepository.findAllById(ids);
        for (User u : users) {
            ensureMember(channel, u, ChannelMember.Role.MEMBER);
        }
    }

    @Operation(summary = "移除成员（仅私密房间/DM）")
    @DeleteMapping("/{channelId}/members/{memberUserId}")
    @Transactional
    public void removeMember(@PathVariable Long channelId, @PathVariable Long memberUserId, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanManageMembers(channel, userId);

        ChannelMember target = channelMemberRepository.findByChannel_IdAndUser_Id(channelId, memberUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "成员不存在"));
        if (target.role == ChannelMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不能移除房主");
        }

        channelMemberRepository.deleteByChannel_IdAndUser_Id(channelId, memberUserId);
    }

    @Operation(summary = "退出私密房间/DM")
    @PostMapping("/{channelId}/leave")
    @Transactional
    public void leave(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);
        ChannelMember cm = channelMemberRepository.findByChannel_IdAndUser_Id(channelId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "未加入该频道"));
        if (cm.role == ChannelMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "房主退出前请先转让房主");
        }
        channelMemberRepository.deleteByChannel_IdAndUser_Id(channelId, userId);
    }

    @Operation(summary = "删除自己创建的私密房间")
    @DeleteMapping("/{channelId}")
    @Transactional
    public void deletePrivateRoom(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));

        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (v == Channel.Visibility.PUBLIC) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "公共频道不支持删除");
        }
        if ("dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DM 不支持删除");
        }

        ChannelMember self = channelMemberRepository.findByChannel_IdAndUser_Id(channelId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限"));
        if (self.role != ChannelMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有房主可以删除该私密房间");
        }

        Long createdById = channelRepository.findCreatedByUserId(channelId);
        if (createdById == null || !createdById.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有创建者可以删除该私密房间");
        }

        // 删除邀请码使用记录 -> 邀请码
        List<Long> inviteIds = inviteRepository.findIdsByChannelId(channelId);
        if (inviteIds != null && !inviteIds.isEmpty()) {
            inviteUsageRepository.deleteByInviteIds(inviteIds);
        }
        inviteRepository.deleteByChannelId(channelId);

        // 删除消息（级联删除已读状态）
        List<Message> messages = messageRepository.findByChannelId(channelId);
        if (messages != null && !messages.isEmpty()) {
            messageRepository.deleteAll(messages);
        }

        // 删除成员
        channelMemberRepository.deleteByChannel_Id(channelId);

        // 删除频道
        channelRepository.delete(channel);
    }

    public static class TransferOwnerRequest {
        public Long newOwnerUserId;
    }

    @Operation(summary = "转让房主（仅私密房间）")
    @PostMapping("/{channelId}/transfer-owner")
    @Transactional
    public void transferOwner(@PathVariable Long channelId, @RequestBody TransferOwnerRequest req, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (v == Channel.Visibility.PUBLIC) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "公共频道不支持转让房主");
        }
        if ("dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DM 不支持转让房主");
        }

        ChannelMember self = channelMemberRepository.findByChannel_IdAndUser_Id(channelId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限"));
        if (self.role != ChannelMember.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有房主可以转让房主");
        }

        if (req == null || req.newOwnerUserId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "newOwnerUserId 不能为空");
        }
        ChannelMember target = channelMemberRepository.findByChannel_IdAndUser_Id(channelId, req.newOwnerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "新房主必须是房间成员"));

        self.role = ChannelMember.Role.ADMIN;
        target.role = ChannelMember.Role.OWNER;
        channelMemberRepository.save(self);
        channelMemberRepository.save(target);
    }

    @Operation(summary = "创建邀请码（仅私密房间房主/管理员）")
    @PostMapping("/{channelId}/invites")
    @Transactional
    public ChannelInviteDto createInvite(
            @PathVariable Long channelId,
            @RequestBody(required = false) CreateInviteRequest req,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));

        if (channel.visibility == Channel.Visibility.PUBLIC) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "公共频道不支持邀请码");
        }
        if ("dm".equalsIgnoreCase(channel.type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DM 不支持邀请码");
        }

        ensureCanManageMembers(channel, userId);

        Integer expiresInDays = req == null ? null : req.expiresInDays;
        int days = expiresInDays == null ? DEFAULT_INVITE_EXPIRES_DAYS : Math.max(1, expiresInDays);
        ChannelInvite invite = createOrReplaceInvite(channel, currentUser, days);
        return ChannelInviteDto.from(invite, 0L);
    }

    public static class CreateInviteRequest {
        public Integer expiresInDays;
    }

    @Operation(summary = "获取频道的邀请码列表（仅房主/管理员）")
    @GetMapping("/{channelId}/invites")
    public List<ChannelInviteDto> listInvites(@PathVariable Long channelId, Principal principal) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanManageMembers(channel, userId);

        java.time.Instant now = java.time.Instant.now();
        List<ChannelInvite> invites = inviteRepository.findValidActiveByChannelIdWithCreatedBy(channelId, now);
        if (invites.isEmpty()) return List.of();
        ChannelInvite invite = invites.get(0);
        Long usageCount = inviteUsageRepository.countByInvite_Id(invite.id);
        return List.of(ChannelInviteDto.from(invite, usageCount));
    }

    @Operation(summary = "撤销邀请码（仅房主/管理员）")
    @DeleteMapping("/{channelId}/invites/{inviteId}")
    @Transactional
    public void revokeInvite(@PathVariable Long channelId, @PathVariable Long inviteId, Principal principal) {
        Long userId = requireUserId(principal);
        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanManageMembers(channel, userId);

        ChannelInvite invite = inviteRepository.findById(inviteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "邀请码不存在"));

        if (!invite.channel.id.equals(channelId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "邀请码不属于该频道");
        }
        if (invite.status == ChannelInvite.Status.REVOKED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "邀请码已撤销");
        }

        invite.status = ChannelInvite.Status.REVOKED;
        invite.revokedAt = java.time.Instant.now();
        invite.revokedBy = currentUser;
        inviteRepository.save(invite);
    }

    @Operation(summary = "查看邀请码使用记录（仅房主/管理员）")
    @GetMapping("/{channelId}/invites/{inviteId}/usages")
    @Transactional(readOnly = true)
    public Map<String, Object> getInviteUsages(
            @PathVariable Long channelId,
            @PathVariable Long inviteId,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
        ensureCanManageMembers(channel, userId);

        ChannelInvite invite = inviteRepository.findById(inviteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "邀请码不存在"));

        if (!invite.channel.id.equals(channelId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "邀请码不属于该频道");
        }

        List<InviteUsageDto> usages = inviteUsageRepository.findWithUserByInviteId(inviteId).stream()
                .map(InviteUsageDto::from)
                .toList();

        return Map.of("items", usages);
    }

    @Operation(summary = "使用邀请码加入频道")
    @PostMapping("/join/{code}")
    @Transactional
    public ChannelDto joinByInviteCode(@PathVariable String code, Principal principal) {
        Long userId = requireUserId(principal);
        User currentUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录"));

        String trimmedCode = code == null ? "" : code.trim();
        if (trimmedCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "邀请码不能为空");
        }
        java.time.Instant now = java.time.Instant.now();
        ChannelInvite invite = inviteRepository.findValidActiveByCodeIgnoreCaseWithChannel(trimmedCode, now)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "邀请码不存在或已失效"));

        Channel channel = invite.channel;

        // 检查是否已是成员
        java.util.Optional<ChannelMember> existingMember = channelMemberRepository.findByChannel_IdAndUser_Id(channel.id, userId);

        if (existingMember.isEmpty()) {
            // 未是成员，加入频道
            ChannelMember cm = new ChannelMember();
            cm.channel = channel;
            cm.user = currentUser;
            cm.role = ChannelMember.Role.MEMBER;
            channelMemberRepository.save(cm);
        }

        // 记录使用（即使已是成员也记录）
        boolean alreadyRecorded = inviteUsageRepository.findWithUserByInviteId(invite.id).stream()
                .anyMatch(usage -> usage.user.id.equals(userId));
        if (!alreadyRecorded) {
            ChannelInviteUsage usage = new ChannelInviteUsage();
            usage.invite = invite;
            usage.user = currentUser;
            inviteUsageRepository.save(usage);
        }

        return toDtoForUser(channel, userId);
    }

    private Long requireUserId(Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        return Long.valueOf(principal.getName());
    }

    private void ensureCanAccess(Channel channel, Long userId) {
        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (v == Channel.Visibility.PUBLIC) return;
        if (!channelMemberRepository.existsByChannel_IdAndUser_Id(channel.id, userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问该频道");
        }
    }

    private void ensureCanManageMembers(Channel channel, Long userId) {
        ensureCanAccess(channel, userId);
        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        if (v == Channel.Visibility.PUBLIC) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "公共频道不支持成员管理");
        }

        ChannelMember self = channelMemberRepository.findByChannel_IdAndUser_Id(channel.id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限"));
        if (self.role != ChannelMember.Role.OWNER && self.role != ChannelMember.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限管理成员");
        }
    }

    private ChannelDto toDtoForUser(Channel channel, Long userId) {
        ChannelDto dto = ChannelDto.from(channel);

        Channel.Visibility v = channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
        dto.visibility = v.name();

        if ("dm".equalsIgnoreCase(channel.type)) {
            dto.displayName = resolveDmDisplayName(channel.id, userId);
            java.time.Instant hiddenAt = channelClearStateRepository.findHiddenAt(channel.id, userId);
            dto.isHidden = hiddenAt != null;
        } else {
            dto.displayName = channel.name;
            dto.isHidden = false;
        }

        dto.slowModeSeconds = channel.slowModeSeconds == null ? 0 : channel.slowModeSeconds;

        ChannelMember self = channelMemberRepository.findByChannel_IdAndUser_Id(channel.id, userId).orElse(null);
        if (self != null) {
            dto.myRole = self.role.name();
            dto.memberCount = channelMemberRepository.countByChannel_Id(channel.id);
        }
        return dto;
    }

    private String resolveDmDisplayName(Long channelId, Long viewerUserId) {
        List<ChannelMember> members = channelMemberRepository.findWithUserByChannelId(channelId);
        for (ChannelMember cm : members) {
            if (!cm.user.id.equals(viewerUserId)) return cm.user.name;
        }
        return "DM";
    }

    private Channel.Visibility parseVisibility(String value) {
        if (value == null) return null;
        String v = value.trim().toUpperCase();
        if (v.isBlank()) return null;
        try {
            return Channel.Visibility.valueOf(v);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "visibility 只能是 PUBLIC 或 PRIVATE");
        }
    }

    private String generateDefaultRoomName(List<User> invitedUsers) {
        if (invitedUsers == null || invitedUsers.isEmpty()) return "私密房间";
        List<String> names = invitedUsers.stream().map(u -> u.name).filter(Objects::nonNull).filter(s -> !s.isBlank()).toList();
        if (names.isEmpty()) return "私密房间";
        int max = Math.min(3, names.size());
        String head = String.join("、", names.subList(0, max));
        if (names.size() <= 3) return head;
        return head + " 等" + names.size() + "人";
    }

    private String dmKey(Long a, Long b) {
        Long min = Math.min(a, b);
        Long max = Math.max(a, b);
        return "dm:" + min + ":" + max;
    }

    private void ensureMember(Channel channel, User user, ChannelMember.Role role) {
        ChannelMember existing = channelMemberRepository.findByChannel_IdAndUser_Id(channel.id, user.id).orElse(null);
        if (existing != null) return;
        ChannelMember cm = new ChannelMember();
        cm.channel = channel;
        cm.user = user;
        cm.role = role;
        channelMemberRepository.save(cm);
    }

    private ChannelInvite createOrReplaceInvite(Channel channel, User operator, int expiresInDays) {
        if (channel == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "频道不能为空");
        if (operator == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "操作人不能为空");

        // 先撤销所有现存 ACTIVE 邀请码（历史记录保留，但不会再出现在列表里）
        java.time.Instant now = java.time.Instant.now();
        List<ChannelInvite> actives = inviteRepository.findActiveByChannelId(channel.id);
        for (ChannelInvite active : actives) {
            active.status = ChannelInvite.Status.REVOKED;
            active.revokedAt = now;
            active.revokedBy = operator;
            inviteRepository.save(active);
        }

        // 生成唯一邀请码（重试机制）
        String code;
        int maxRetries = 10;
        while (maxRetries-- > 0) {
            code = inviteCodeGenerator.generate();
            if (inviteRepository.findByCodeIgnoreCase(code).isEmpty()) {
                ChannelInvite invite = new ChannelInvite();
                invite.channel = channel;
                invite.code = code;
                invite.createdBy = operator;
                invite.expiresAt = expiresInDays > 0 ? now.plus(java.time.Duration.ofDays(expiresInDays)) : null;
                invite = inviteRepository.save(invite);
                return invite;
            }
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "生成邀请码失败，请重试");
    }
}
