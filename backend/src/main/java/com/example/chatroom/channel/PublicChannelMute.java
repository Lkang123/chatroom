package com.example.chatroom.channel;

import com.example.chatroom.user.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "public_channel_mutes",
        uniqueConstraints = @UniqueConstraint(name = "uk_public_channel_mutes_channel_user", columnNames = {"channel_id", "user_id"}),
        indexes = {
                @Index(name = "idx_public_channel_mutes_channel_id", columnList = "channel_id"),
                @Index(name = "idx_public_channel_mutes_user_id", columnList = "user_id"),
        }
)
public class PublicChannelMute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "channel_id", nullable = false)
    public Long channelId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    public User createdBy;

    @Column(nullable = false)
    public Instant mutedUntil;

    @Column(columnDefinition = "text")
    public String reason;
}

