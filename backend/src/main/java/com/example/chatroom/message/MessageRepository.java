package com.example.chatroom.message;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("SELECT m FROM Message m LEFT JOIN FETCH m.author WHERE m.channelId = :channelId ORDER BY m.createdAt DESC")
    Page<Message> findByChannelIdOrderByCreatedAtDesc(@Param("channelId") Long channelId, Pageable pageable);

    @Query("SELECT m FROM Message m LEFT JOIN FETCH m.author WHERE m.channelId = :channelId AND m.createdAt > :after ORDER BY m.createdAt DESC")
    Page<Message> findByChannelIdAfterOrderByCreatedAtDesc(
            @Param("channelId") Long channelId,
            @Param("after") java.time.Instant after,
            Pageable pageable
    );

    List<Message> findByChannelId(Long channelId);

    List<Message> findByIdInAndChannelId(List<Long> ids, Long channelId);

    @Query("SELECT m FROM Message m LEFT JOIN FETCH m.author WHERE m.id IN :ids")
    List<Message> findByIdInWithAuthor(@Param("ids") List<Long> ids);

    @Query("""
            SELECT m FROM Message m
            LEFT JOIN FETCH m.author
            LEFT JOIN FETCH m.pinnedBy
            WHERE m.channelId = :channelId
              AND m.pinnedAt IS NOT NULL
            ORDER BY m.pinnedAt DESC
            """)
    List<Message> findPinnedByChannelId(@Param("channelId") Long channelId);

    @Query("""
            SELECT m FROM Message m
            WHERE m.channelId = :channelId
              AND m.author.id = :userId
            ORDER BY m.createdAt DESC
            """)
    List<Message> findRecentByChannelIdAndAuthorId(
            @Param("channelId") Long channelId,
            @Param("userId") Long userId,
            Pageable pageable
    );

    @Modifying
    @Query("DELETE FROM Message m WHERE m.channelId = :channelId")
    int deleteByChannelId(@Param("channelId") Long channelId);

    @Query("""
            SELECT COUNT(m) FROM Message m
            WHERE m.channelId = :channelId
              AND m.author.id <> :userId
              AND m.createdAt > :clearedAt
              AND NOT EXISTS (
                SELECT 1 FROM MessageReadStatus rs
                WHERE rs.message.id = m.id AND rs.user.id = :userId
              )
            """)
    long countUnreadForUser(
            @Param("channelId") Long channelId,
            @Param("userId") Long userId,
            @Param("clearedAt") java.time.Instant clearedAt
    );

    @Query("""
            SELECT COUNT(m) FROM Message m
            WHERE m.channelId = :channelId
              AND m.author.id <> :userId
              AND NOT EXISTS (
                SELECT 1 FROM MessageReadStatus rs
                WHERE rs.message.id = m.id AND rs.user.id = :userId
              )
            """)
    long countUnreadForUserNoClear(
            @Param("channelId") Long channelId,
            @Param("userId") Long userId
    );
}
