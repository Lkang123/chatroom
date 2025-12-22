package com.example.chatroom.auth;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "password_reset_appeals")
public class PasswordResetAppeal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 120)
    public String email;

    @Column(length = 500)
    public String reason;

    @Enumerated(EnumType.STRING)
    @Column(length = 16, nullable = false)
    public Status status = Status.PENDING;

    public Instant createdAt = Instant.now();

    public Instant resolvedAt;

    public Long resolvedByUserId;

    @Column(length = 32)
    public String tempPassword;

    public enum Status {
        PENDING, RESOLVED, REJECTED
    }
}
