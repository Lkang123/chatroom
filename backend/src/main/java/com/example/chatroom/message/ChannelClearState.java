package com.example.chatroom.message;

import com.example.chatroom.user.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "channel_clear_states",
        uniqueConstraints = @UniqueConstraint(columnNames = {"channel_id", "user_id"})
)
public class ChannelClearState {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "channel_id", nullable = false)
    public Long channelId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    public User user;

    @Column(name = "cleared_at", nullable = false)
    public Instant clearedAt = Instant.now();

    @Column(name = "hidden_at")
    public Instant hiddenAt;
}
