package com.example.chatroom.config;

import com.example.chatroom.channel.Channel;
import com.example.chatroom.channel.ChannelMember;
import com.example.chatroom.channel.ChannelMemberRepository;
import com.example.chatroom.channel.ChannelRepository;
import com.example.chatroom.message.Message;
import com.example.chatroom.message.MessageRepository;
import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import com.example.chatroom.user.User.Status;
import com.example.chatroom.user.User.Role;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;
    private final MessageRepository messageRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            ChannelRepository channelRepository,
            ChannelMemberRepository channelMemberRepository,
            MessageRepository messageRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.channelRepository = channelRepository;
        this.channelMemberRepository = channelMemberRepository;
        this.messageRepository = messageRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String adminEmail = Optional.ofNullable(System.getenv("ADMIN_EMAIL"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .orElse("alex@example.com");

        // 如果数据库已经有用户但没有 email/password，更新现有用户
        List<User> existingUsers = userRepository.findAll();
        if (!existingUsers.isEmpty()) {
            boolean needsUpdate = existingUsers.stream()
                    .anyMatch(u -> u.email == null || u.password == null);
            if (needsUpdate) {
                // 更新现有用户，添加 email 和 password
                for (User user : existingUsers) {
                    if (user.email == null || user.password == null) {
                        if (user.name.equals("Alex Chen")) {
                            user.email = "alex@example.com";
                            user.password = "123456";
                        } else if (user.name.equals("Mia Zhao")) {
                            user.email = "mia@example.com";
                            user.password = "123456";
                        } else if (user.name.equals("Leo Wang")) {
                            user.email = "leo@example.com";
                            user.password = "123456";
                        } else if (user.name.equals("Sophia Li")) {
                            user.email = "sophia@example.com";
                            user.password = "123456";
                        } else {
                            // 其他用户使用默认值
                            user.email = user.name.toLowerCase().replace(" ", ".") + "@example.com";
                            user.password = "123456";
                        }
                        userRepository.save(user);
                    }
                }
            }

            // 兼容旧数据：把明文密码升级为 BCrypt
            existingUsers = userRepository.findAll();
            for (User user : existingUsers) {
                if (user.password != null && !isBcrypt(user.password)) {
                    user.password = passwordEncoder.encode(user.password);
                    userRepository.save(user);
                }
            }

            // 启动时统一把状态置为离线，避免遗留在线状态
            existingUsers = userRepository.findAll();
            for (User user : existingUsers) {
                if (user.status != Status.OFFLINE) {
                    user.status = Status.OFFLINE;
                    userRepository.save(user);
                }
            }

            // 为已有用户补全虚拟头像 seed（用于 DiceBear）
            existingUsers = userRepository.findAll();
            for (User user : existingUsers) {
                if (user.avatarSeed == null || user.avatarSeed.trim().isEmpty()) {
                    user.avatarSeed = "u" + user.id;
                    userRepository.save(user);
                }
            }

            ensureSingleAdminByEmail(adminEmail);
            ensureLegacyChannelsMigrated(adminEmail);
            return; // 已有数据，不重复插入 demo 数据
        }

        // 创建用户
        User u1 = new User();
        u1.name = "Alex Chen";
        u1.email = "alex@example.com";
        u1.password = passwordEncoder.encode("123456");
        u1.avatarUrl = null;
        u1.avatarSeed = UUID.randomUUID().toString().replace("-", "");
        u1.title = "Frontend Engineer";
        u1.status = Status.OFFLINE;
        u1.role = Role.USER;
        u1.createdAt = Instant.now();
        u1 = userRepository.save(u1);

        User u2 = new User();
        u2.name = "Mia Zhao";
        u2.email = "mia@example.com";
        u2.password = passwordEncoder.encode("123456");
        u2.avatarUrl = null;
        u2.avatarSeed = UUID.randomUUID().toString().replace("-", "");
        u2.title = "Product Designer";
        u2.status = Status.OFFLINE;
        u2.role = Role.USER;
        u2.createdAt = Instant.now();
        u2 = userRepository.save(u2);

        User u3 = new User();
        u3.name = "Leo Wang";
        u3.email = "leo@example.com";
        u3.password = passwordEncoder.encode("123456");
        u3.avatarUrl = null;
        u3.avatarSeed = UUID.randomUUID().toString().replace("-", "");
        u3.title = "Backend Engineer";
        u3.status = Status.OFFLINE;
        u3.role = Role.USER;
        u3.createdAt = Instant.now();
        u3 = userRepository.save(u3);

        User u4 = new User();
        u4.name = "Sophia Li";
        u4.email = "sophia@example.com";
        u4.password = passwordEncoder.encode("123456");
        u4.avatarUrl = null;
        u4.avatarSeed = UUID.randomUUID().toString().replace("-", "");
        u4.title = "QA Lead";
        u4.status = Status.OFFLINE;
        u4.role = Role.USER;
        u4.createdAt = Instant.now();
        u4 = userRepository.save(u4);

        ensureSingleAdminByEmail(adminEmail);

        // 创建频道
        Channel c1 = new Channel();
        c1.name = "general";
        c1.type = "text";
        c1.visibility = Channel.Visibility.PUBLIC;
        c1.topic = "公告、每日站会和日常闲聊";
        c1.createdAt = Instant.now();
        c1.createdBy = u1;
        c1 = channelRepository.save(c1);

        Channel c2 = new Channel();
        c2.name = "frontend";
        c2.type = "text";
        c2.visibility = Channel.Visibility.PUBLIC;
        c2.topic = "前端讨论、界面评审和性能优化小技巧";
        c2.createdAt = Instant.now();
        c2.createdBy = u1;
        c2 = channelRepository.save(c2);

        Channel c3 = new Channel();
        c3.name = "design-system";
        c3.type = "text";
        c3.visibility = Channel.Visibility.PUBLIC;
        c3.topic = "设计 Token、组件库和交互体验模式";
        c3.createdAt = Instant.now();
        c3.createdBy = u1;
        c3 = channelRepository.save(c3);

        Channel c4 = new Channel();
        c4.name = "Mia Zhao";
        c4.type = "dm";
        c4.visibility = Channel.Visibility.PRIVATE;
        c4.topic = "交接与原型讨论";
        c4.createdAt = Instant.now();
        c4.createdBy = u1;
        c4 = channelRepository.save(c4);

        Channel c5 = new Channel();
        c5.name = "Leo Wang";
        c5.type = "dm";
        c5.visibility = Channel.Visibility.PRIVATE;
        c5.topic = "API 约定与调试问题";
        c5.createdAt = Instant.now();
        c5.createdBy = u1;
        c5 = channelRepository.save(c5);

        ensureDmLegacyMembersAndKeys(u1);

        // 创建消息
        Instant now = Instant.now();
        List.of(
            createMessage(c1.id, u2, "早上好～今天 standup 我会分享新的聊天室原型 ✨", now.minusSeconds(45 * 60)),
            createMessage(c1.id, u3, "太好了，我这边也准备了实时消息的 demo，可以一起看下。", now.minusSeconds(44 * 60)),
            createMessage(c1.id, u1, "Nice，今天可以先把 UI 版本敲定下来 👀", now.minusSeconds(40 * 60)),
            createMessage(c1.id, u1, "记得大家在 mock 数据里多放点内容，看起来会更真实。", now.minusSeconds(39 * 60)),
            createMessage(c1.id, u2, "我会参考 Slack / Discord 的布局，做一点玻璃拟态的感觉～", now.minusSeconds(37 * 60)),
            createMessage(c1.id, u4, "记得颜色和对比度要注意下可访问性 👍", now.minusSeconds(36 * 60)),
            createMessage(c2.id, u1, "我打算用 Vue 3 + Vite + Tailwind 来搭这个聊天室。", now.minusSeconds(20 * 60)),
            createMessage(c2.id, u3, "可以顺便做下 message 分组样式，比如连续发送隐藏头像那种。", now.minusSeconds(19 * 60)),
            createMessage(c3.id, u2, "我在 Figma 更新了一版 token，背景/边框/阴影都统一了一下。", now.minusSeconds(12 * 60)),
            createMessage(c4.id, u2, "有空帮我看下 chat input 的交互吗？想确认下表情和附件的优先级。", now.minusSeconds(6 * 60)),
            createMessage(c4.id, u1, "当然，等我把主布局写完就过来～", now.minusSeconds(5 * 60))
        ).forEach(messageRepository::save);
    }

    private Message createMessage(Long channelId, User author, String content, Instant createdAt) {
        Message m = new Message();
        m.channelId = channelId;
        m.author = author;
        m.content = content;
        m.createdAt = createdAt;
        return m;
    }

    private void ensureSingleAdminByEmail(String adminEmail) {
        User admin = userRepository.findAll()
                .stream()
                .filter(u -> adminEmail.equalsIgnoreCase(u.email))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("未找到管理员账号，请检查 ADMIN_EMAIL: " + adminEmail));

        List<User> users = userRepository.findAll();
        for (User user : users) {
            Role desired = user.id.equals(admin.id) ? Role.ADMIN : Role.USER;
            if (user.role != desired) {
                user.role = desired;
                userRepository.save(user);
            }
        }
    }

    private void ensureLegacyChannelsMigrated(String adminEmail) {
        User admin = userRepository.findAll()
                .stream()
                .filter(u -> adminEmail.equalsIgnoreCase(u.email))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("未找到管理员账号，请检查 ADMIN_EMAIL: " + adminEmail));

        List<Channel> channels = channelRepository.findAll();
        for (Channel c : channels) {
            if (c.visibility == null) {
                c.visibility = "dm".equalsIgnoreCase(c.type) ? Channel.Visibility.PRIVATE : Channel.Visibility.PUBLIC;
            }
            if (c.createdBy == null) {
                c.createdBy = admin;
            }
            channelRepository.save(c);
        }

        ensureDmLegacyMembersAndKeys(admin);
    }

    private void ensureDmLegacyMembersAndKeys(User admin) {
        List<Channel> dmChannels = channelRepository.findAll()
                .stream()
                .filter(c -> "dm".equalsIgnoreCase(c.type))
                .toList();

        List<User> users = userRepository.findAll();
        for (Channel dm : dmChannels) {
            if (dm.visibility == null) dm.visibility = Channel.Visibility.PRIVATE;
            if (dm.createdBy == null) dm.createdBy = admin;

            User other = users.stream()
                    .filter(u -> u.name != null && u.name.equalsIgnoreCase(dm.name))
                    .findFirst()
                    .orElse(null);
            if (other == null) {
                channelRepository.save(dm);
                continue;
            }

            dm.uniqueKey = dmKey(admin.id, other.id);
            channelRepository.save(dm);

            ensureMember(dm, admin, ChannelMember.Role.OWNER);
            ensureMember(dm, other, ChannelMember.Role.MEMBER);
        }
    }

    private String dmKey(Long a, Long b) {
        List<Long> ids = List.of(a, b).stream().sorted(Comparator.naturalOrder()).toList();
        return "dm:" + ids.get(0) + ":" + ids.get(1);
    }

    private void ensureMember(Channel channel, User user, ChannelMember.Role role) {
        if (channelMemberRepository.existsByChannel_IdAndUser_Id(channel.id, user.id)) return;
        ChannelMember member = new ChannelMember();
        member.channel = channel;
        member.user = user;
        member.role = role;
        member.joinedAt = Instant.now();
        channelMemberRepository.save(member);
    }

    private boolean isBcrypt(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }
}
