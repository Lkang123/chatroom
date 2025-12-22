package com.example.chatroom.channel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PublicChannelMuteRepository extends JpaRepository<PublicChannelMute, Long> {

    @Query("""
        SELECT m FROM PublicChannelMute m
        JOIN FETCH m.user
        JOIN FETCH m.createdBy
        WHERE m.channelId = :channelId
          AND m.mutedUntil > :now
        ORDER BY m.createdAt DESC
        """)
    List<PublicChannelMute> findActiveByChannelId(@Param("channelId") Long channelId, @Param("now") Instant now);

    @Query("""
        SELECT m FROM PublicChannelMute m
        WHERE m.channelId = :channelId
          AND m.user.id = :userId
        """)
    Optional<PublicChannelMute> findByChannelIdAndUserId(@Param("channelId") Long channelId, @Param("userId") Long userId);

    @Query("""
        SELECT m FROM PublicChannelMute m
        WHERE m.channelId = :channelId
          AND m.user.id = :userId
          AND m.mutedUntil > :now
        """)
    Optional<PublicChannelMute> findActiveByChannelIdAndUserId(
            @Param("channelId") Long channelId,
            @Param("userId") Long userId,
            @Param("now") Instant now
    );

    @Modifying
    @Query("DELETE FROM PublicChannelMute m WHERE m.channelId = :channelId")
    int deleteByChannelId(@Param("channelId") Long channelId);
}
