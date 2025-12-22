package com.example.chatroom.message;

import com.example.chatroom.user.User;

import java.time.Instant;

public class MessageDto {
    public Long id;
    public Long channelId;
    public AuthorDto author;
    public String content;
    public Boolean announcement;
    public ReplyToDto replyTo;
    public Instant createdAt;
    public Instant editedAt;
    public Boolean revoked;
    public Instant revokedAt;
    public String revokedReason;
    public Boolean pinned;
    public Instant pinnedAt;
    public Integer readCount;
    public Boolean isReadByMe;
    public String tempId;

    public static class AuthorDto {
        public Long id;
        public String name;
        public String avatarUrl;
        public String avatarSeed;
        public String title;
        public String status;
    }

    public static class ReplyToDto {
        public Long id;
        public String authorName;
        public String contentPreview;
        public Boolean deleted;
    }

    public static MessageDto from(Message m) {
        return from(m, null);
    }

    public static MessageDto from(Message m, String tempId) {
        MessageDto dto = new MessageDto();
        dto.id = m.id;
        dto.channelId = m.channelId;
        dto.content = m.content;
        dto.announcement = Boolean.TRUE.equals(m.announcement);
        dto.replyTo = null;
        dto.createdAt = m.createdAt;
        dto.editedAt = m.editedAt;
        dto.revoked = m.revokedAt != null;
        dto.revokedAt = m.revokedAt;
        dto.revokedReason = m.revokedReason;
        dto.pinned = m.pinnedAt != null;
        dto.pinnedAt = m.pinnedAt;
        dto.readCount = 0;
        dto.isReadByMe = false;
        dto.tempId = tempId;

        User u = m.author;
        if (u != null) {
            AuthorDto a = new AuthorDto();
            a.id = u.id;
            a.name = u.name;
            a.avatarUrl = u.avatarUrl;
            a.avatarSeed = u.avatarSeed;
            a.title = u.title;
            a.status = u.status != null ? u.status.name() : null;
            dto.author = a;
        }

        return dto;
    }

    public static void attachReplyTo(MessageDto dto, Long replyToId, Message replied) {
        if (dto == null || replyToId == null) return;
        ReplyToDto r = new ReplyToDto();
        r.id = replyToId;
        if (replied == null) {
            r.deleted = true;
            dto.replyTo = r;
            return;
        }
        r.deleted = replied.revokedAt != null;
        User au = replied.author;
        r.authorName = au != null ? au.name : null;
        r.contentPreview = r.deleted ? "" : firstLinePreview(replied.content);
        dto.replyTo = r;
    }

    private static String firstLinePreview(String content) {
        if (content == null) return "";
        String trimmed = content.strip();
        if (trimmed.isEmpty()) return "";
        int newline = trimmed.indexOf('\n');
        String firstLine = newline >= 0 ? trimmed.substring(0, newline) : trimmed;
        int max = 80;
        if (firstLine.length() <= max) return firstLine;
        return firstLine.substring(0, max) + "…";
    }
}
