package com.example.chatroom.channel;

import com.example.chatroom.user.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "channels")
public class Channel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 100)
    public String name;

    /**
     * text | dm
     */
    @Column(nullable = false, length = 16)
    public String type;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    public Visibility visibility = Visibility.PUBLIC;

    @Column(columnDefinition = "text")
    public String topic;

    /**
     * Public channel settings: slow mode in seconds (0 = off).
     */
    @Column
    public Integer slowModeSeconds = 0;

    /**
     * Used for DM channel deduplication, e.g. dm:{minUserId}:{maxUserId}
     */
    @Column(unique = true, length = 64)
    public String uniqueKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id")
    public User createdBy;

    public Instant createdAt = Instant.now();

    public enum Visibility {
        PUBLIC, PRIVATE
    }
}
