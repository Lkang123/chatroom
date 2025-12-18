package com.example.chatroom.channel;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ChannelAccessService {

    private final ChannelRepository channelRepository;
    private final ChannelMemberRepository channelMemberRepository;

    public ChannelAccessService(ChannelRepository channelRepository, ChannelMemberRepository channelMemberRepository) {
        this.channelRepository = channelRepository;
        this.channelMemberRepository = channelMemberRepository;
    }

    public Channel requireChannelHttp(Long channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
    }

    public Channel requireChannelWs(Long channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalArgumentException("频道不存在"));
    }

    public Channel.Visibility visibilityOf(Channel channel) {
        return channel.visibility == null ? Channel.Visibility.PUBLIC : channel.visibility;
    }

    public void requireCanAccessHttp(Long channelId, Long userId) {
        Channel channel = requireChannelHttp(channelId);
        Channel.Visibility v = visibilityOf(channel);
        if (v == Channel.Visibility.PUBLIC) return;
        if (!channelMemberRepository.existsByChannel_IdAndUser_Id(channelId, userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问该频道");
        }
    }

    public void requireCanAccessWs(Long channelId, Long userId) {
        Channel channel = requireChannelWs(channelId);
        Channel.Visibility v = visibilityOf(channel);
        if (v == Channel.Visibility.PUBLIC) return;
        if (!channelMemberRepository.existsByChannel_IdAndUser_Id(channelId, userId)) {
            throw new IllegalArgumentException("无权限访问该频道");
        }
    }
}

