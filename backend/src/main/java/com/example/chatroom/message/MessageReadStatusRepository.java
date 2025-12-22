package com.example.chatroom.message;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface MessageReadStatusRepository extends JpaRepository<MessageReadStatus, Long> {

    boolean existsByMessageIdAndUserId(Long messageId, Long userId);

    Optional<MessageReadStatus> findByMessageIdAndUserId(Long messageId, Long userId);

    long countByMessageId(Long messageId);

    @Query("""
            SELECT rs.message.id, COUNT(rs)
            FROM MessageReadStatus rs
            WHERE rs.message.id IN :messageIds
            GROUP BY rs.message.id
            """)
    List<Object[]> countByMessageIds(@Param("messageIds") List<Long> messageIds);

    @Query("""
            SELECT rs.message.id
            FROM MessageReadStatus rs
            WHERE rs.user.id = :userId
              AND rs.message.id IN :messageIds
            """)
    List<Long> findReadMessageIdsByUser(
            @Param("userId") Long userId,
            @Param("messageIds") List<Long> messageIds
    );

    @Query("SELECT rs FROM MessageReadStatus rs JOIN FETCH rs.user WHERE rs.message.id = :messageId ORDER BY rs.readAt ASC")
    List<MessageReadStatus> findWithUserByMessageIdOrderByReadAtAsc(@Param("messageId") Long messageId);

    @Modifying
    @Query("DELETE FROM MessageReadStatus rs WHERE rs.message.channelId = :channelId")
    int deleteByChannelId(@Param("channelId") Long channelId);

    @Modifying
    @Query("DELETE FROM MessageReadStatus rs WHERE rs.message.id = :messageId")
    int deleteByMessageId(@Param("messageId") Long messageId);
}
