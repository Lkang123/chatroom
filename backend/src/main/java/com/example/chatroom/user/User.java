package com.example.chatroom.user;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 100)
    public String name;

    @Column(unique = true, nullable = false, length = 100)
    public String email;

    @Column(nullable = false)
    public String password; // MVP: 简单存储，生产环境应该加密

    public String avatarUrl;

    @Column(length = 64)
    public String avatarSeed;

    public String title;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    public Status status = Status.ONLINE;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    public Role role = Role.USER;

    public Instant createdAt = Instant.now();

    public enum Status {
        ONLINE, IDLE, DND, OFFLINE
    }

    public enum Role {
        ADMIN, USER
    }
}
