package com.example.chatroom.message;

import java.time.Instant;

public class MessageReadDto {
    public Long userId;
    public String userName;
    public String avatarUrl;
    public String avatarSeed;
    public Instant readAt;
}
