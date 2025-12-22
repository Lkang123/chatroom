package com.example.chatroom.channel;

import com.example.chatroom.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "channel_invites",
    indexes = {
        @Index(name = "idx_channel_invites_code", columnList = "code"),
        @Index(name = "idx_channel_invites_channel_id", columnList = "channel_id")
    }
)
public class ChannelInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    public Channel channel;

    @Column(unique = true, nullable = false, length = 8)
    public String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    public User createdBy;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    @Column
    public Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    public Status status = Status.ACTIVE;

    @Column
    public Instant revokedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revoked_by_user_id")
    public User revokedBy;

    public enum Status {
        ACTIVE, REVOKED
    }
}
