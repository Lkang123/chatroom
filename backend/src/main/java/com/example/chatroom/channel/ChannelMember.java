package com.example.chatroom.channel;

import com.example.chatroom.user.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "channel_members",
        uniqueConstraints = @UniqueConstraint(name = "uk_channel_members_channel_user", columnNames = {"channel_id", "user_id"})
)
public class ChannelMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    public Channel channel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    public Role role = Role.MEMBER;

    @Column(nullable = false)
    public Instant joinedAt = Instant.now();

    public enum Role {
        OWNER, ADMIN, MEMBER
    }
}

