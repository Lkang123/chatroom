package com.example.chatroom.channel;

import java.time.Instant;

public class InviteUsageDto {
    public Long userId;
    public String userName;
    public String avatarUrl;
    public Instant usedAt;

    public static InviteUsageDto from(ChannelInviteUsage usage) {
        InviteUsageDto dto = new InviteUsageDto();
        dto.userId = usage.user.id;
        dto.userName = usage.user.name;
        dto.avatarUrl = usage.user.avatarUrl;
        dto.usedAt = usage.usedAt;
        return dto;
    }
}
