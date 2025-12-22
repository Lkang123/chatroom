package com.example.chatroom.message;

import com.example.chatroom.user.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "message_reports",
        indexes = {
                @Index(name = "idx_message_reports_channel_id", columnList = "channel_id"),
                @Index(name = "idx_message_reports_message_id", columnList = "message_id"),
                @Index(name = "idx_message_reports_status", columnList = "status"),
        }
)
public class MessageReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "channel_id", nullable = false)
    public Long channelId;

    @Column(name = "message_id", nullable = false)
    public Long messageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_by_user_id", nullable = false)
    public User reportedBy;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    public Status status = Status.OPEN;

    @Column(columnDefinition = "text")
    public String reason;

    public Instant resolvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_user_id")
    public User resolvedBy;

    @Column(columnDefinition = "text")
    public String resolutionNote;

    public enum Status {
        OPEN, RESOLVED
    }
}

