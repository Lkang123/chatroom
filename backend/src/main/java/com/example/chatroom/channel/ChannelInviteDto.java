package com.example.chatroom.channel;

import java.time.Instant;

public class ChannelInviteDto {
    public Long id;
    public String code;
    public Long createdByUserId;
    public String createdByUserName;
    public Instant createdAt;
    public Instant expiresAt;
    public String status;
    public Long usageCount;

    public static ChannelInviteDto from(ChannelInvite invite, Long usageCount) {
        ChannelInviteDto dto = new ChannelInviteDto();
        dto.id = invite.id;
        dto.code = invite.code;
        dto.createdByUserId = invite.createdBy.id;
        dto.createdByUserName = invite.createdBy.name;
        dto.createdAt = invite.createdAt;
        dto.expiresAt = invite.expiresAt;
        dto.status = invite.status != null ? invite.status.name() : null;
        dto.usageCount = usageCount;
        return dto;
    }
}
