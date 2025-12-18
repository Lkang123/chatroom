package com.example.chatroom.channel;

import com.example.chatroom.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "channel_invite_usages",
    indexes = {
        @Index(name = "idx_invite_usages_invite_id", columnList = "invite_id"),
        @Index(name = "idx_invite_usages_user_id", columnList = "user_id")
    }
)
public class ChannelInviteUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invite_id", nullable = false)
    public ChannelInvite invite;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(nullable = false)
    public Instant usedAt = Instant.now();
}
