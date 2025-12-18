package com.example.chatroom.channel;

public class ChannelDto {
    public Long id;
    public String name;
    public String type;
    public String topic;
    public String visibility;
    public String displayName;
    public String myRole;
    public Long memberCount;
    public Boolean isHidden;

    public static ChannelDto from(Channel channel) {
        ChannelDto dto = new ChannelDto();
        dto.id = channel.id;
        dto.name = channel.name;
        dto.type = channel.type;
        dto.topic = channel.topic;
        dto.visibility = channel.visibility == null ? null : channel.visibility.name();
        dto.isHidden = false;
        return dto;
    }
}
