package com.example.chatroom.message;

import com.example.chatroom.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "messages",
        indexes = {
                @Index(name = "idx_messages_channel_created_at", columnList = "channel_id, created_at"),
                @Index(name = "idx_messages_channel_pinned_at", columnList = "channel_id, pinned_at")
        }
)
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public Long channelId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    public User author;

    @Column(nullable = false, columnDefinition = "text")
    public String content;

    /**
     * 公共频道公告/通知消息（前端渲染为系统样式，不按普通聊天气泡展示）。
     * Nullable to avoid startup failure before schema update.
     */
    @Column
    public Boolean announcement;

    // 回复引用的消息 ID（不做外键约束，避免频道整体删除时出现自引用约束问题）
    @Column(name = "reply_to_message_id")
    public Long replyToMessageId;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    public Instant editedAt;

    public Instant revokedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revoked_by_user_id")
    public User revokedBy;

    @Column(columnDefinition = "text")
    public String revokedReason;

    public Instant pinnedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pinned_by_user_id")
    public User pinnedBy;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<MessageReadStatus> readStatuses = new ArrayList<>();

    public int getReadCount() {
        return readStatuses == null ? 0 : readStatuses.size();
    }
}
