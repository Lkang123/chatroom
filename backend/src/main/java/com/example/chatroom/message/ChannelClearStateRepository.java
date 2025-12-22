package com.example.chatroom.message;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ChannelClearStateRepository extends JpaRepository<ChannelClearState, Long> {

    Optional<ChannelClearState> findByChannelIdAndUser_Id(Long channelId, Long userId);

    @Query("SELECT MAX(s.clearedAt) FROM ChannelClearState s WHERE s.channelId = :channelId AND s.user.id = :userId")
    Instant findClearedAt(@Param("channelId") Long channelId, @Param("userId") Long userId);

    @Query("SELECT MAX(s.hiddenAt) FROM ChannelClearState s WHERE s.channelId = :channelId AND s.user.id = :userId")
    Instant findHiddenAt(@Param("channelId") Long channelId, @Param("userId") Long userId);

    @Modifying
    @Query("UPDATE ChannelClearState s SET s.hiddenAt = null WHERE s.channelId = :channelId AND s.hiddenAt IS NOT NULL")
    int clearHiddenAtForChannel(@Param("channelId") Long channelId);

    @Modifying
    @Query("DELETE FROM ChannelClearState s WHERE s.channelId = :channelId")
    int deleteByChannelId(@Param("channelId") Long channelId);
}
