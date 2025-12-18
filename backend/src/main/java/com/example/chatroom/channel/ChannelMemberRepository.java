package com.example.chatroom.channel;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChannelMemberRepository extends JpaRepository<ChannelMember, Long> {

    boolean existsByChannel_IdAndUser_Id(Long channelId, Long userId);

    List<ChannelMember> findByChannel_Id(Long channelId);

    @Query("SELECT cm FROM ChannelMember cm JOIN FETCH cm.user WHERE cm.channel.id = :channelId")
    List<ChannelMember> findWithUserByChannelId(@Param("channelId") Long channelId);

    List<ChannelMember> findByUser_Id(Long userId);

    Optional<ChannelMember> findByChannel_IdAndUser_Id(Long channelId, Long userId);

    long countByChannel_Id(Long channelId);

    void deleteByChannel_Id(Long channelId);

    void deleteByChannel_IdAndUser_Id(Long channelId, Long userId);
}
