package com.example.chatroom.channel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChannelInviteRepository extends JpaRepository<ChannelInvite, Long> {

    Optional<ChannelInvite> findByCode(String code);

    Optional<ChannelInvite> findByCodeIgnoreCase(String code);

    @Query("SELECT ci FROM ChannelInvite ci JOIN FETCH ci.channel WHERE lower(ci.code) = lower(:code)")
    Optional<ChannelInvite> findByCodeIgnoreCaseWithChannel(@Param("code") String code);

    @Query("""
        SELECT ci FROM ChannelInvite ci
        JOIN FETCH ci.channel
        WHERE lower(ci.code) = lower(:code)
          AND ci.status = 'ACTIVE'
          AND (ci.expiresAt IS NULL OR ci.expiresAt > :now)
        """)
    Optional<ChannelInvite> findValidActiveByCodeIgnoreCaseWithChannel(
        @Param("code") String code,
        @Param("now") java.time.Instant now
    );

    @Query("SELECT ci.id FROM ChannelInvite ci WHERE ci.channel.id = :channelId")
    List<Long> findIdsByChannelId(@Param("channelId") Long channelId);

    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM ChannelInvite ci WHERE ci.channel.id = :channelId")
    int deleteByChannelId(@Param("channelId") Long channelId);

    @Query("SELECT ci FROM ChannelInvite ci WHERE ci.channel.id = :channelId AND ci.status = 'ACTIVE'")
    List<ChannelInvite> findActiveByChannelId(@Param("channelId") Long channelId);

    @Query("SELECT ci FROM ChannelInvite ci JOIN FETCH ci.createdBy WHERE ci.channel.id = :channelId AND ci.status = 'ACTIVE'")
    List<ChannelInvite> findActiveByChannelIdWithCreatedBy(@Param("channelId") Long channelId);

    @Query("""
        SELECT ci FROM ChannelInvite ci
        JOIN FETCH ci.createdBy
        WHERE ci.channel.id = :channelId
          AND ci.status = 'ACTIVE'
          AND (ci.expiresAt IS NULL OR ci.expiresAt > :now)
        ORDER BY ci.createdAt DESC
        """)
    List<ChannelInvite> findValidActiveByChannelIdWithCreatedBy(
        @Param("channelId") Long channelId,
        @Param("now") java.time.Instant now
    );
}
