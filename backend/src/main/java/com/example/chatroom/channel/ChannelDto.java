package com.example.chatroom.channel;

public class ChannelDto {
    public Long id;
    public String name;
    public String type;
    public String topic;
    public java.time.Instant createdAt;
    public String visibility;
    public String displayName;
    public String myRole;
    public Long memberCount;
    public Boolean isHidden;
    public Integer slowModeSeconds;

    public static ChannelDto from(Channel channel) {
        ChannelDto dto = new ChannelDto();
        dto.id = channel.id;
        dto.name = channel.name;
        dto.type = channel.type;
        dto.topic = channel.topic;
        dto.createdAt = channel.createdAt;
        dto.visibility = channel.visibility == null ? null : channel.visibility.name();
        dto.isHidden = false;
        dto.slowModeSeconds = channel.slowModeSeconds == null ? 0 : channel.slowModeSeconds;
        return dto;
    }
}
