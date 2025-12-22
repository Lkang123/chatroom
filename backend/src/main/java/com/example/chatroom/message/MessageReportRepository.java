package com.example.chatroom.message;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageReportRepository extends JpaRepository<MessageReport, Long> {

    @Query("""
        SELECT r FROM MessageReport r
        JOIN FETCH r.reportedBy
        WHERE r.channelId = :channelId
          AND r.status = 'OPEN'
        ORDER BY r.createdAt DESC
        """)
    List<MessageReport> findOpenByChannelId(@Param("channelId") Long channelId);

    @Query("""
        SELECT r FROM MessageReport r
        JOIN FETCH r.reportedBy
        WHERE r.status = 'OPEN'
        ORDER BY r.createdAt DESC
        """)
    List<MessageReport> findAllOpen();

    @Query("""
        SELECT r FROM MessageReport r
        WHERE r.messageId = :messageId
          AND r.reportedBy.id = :userId
          AND r.status = 'OPEN'
        """)
    Optional<MessageReport> findOpenByMessageIdAndReporter(@Param("messageId") Long messageId, @Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM MessageReport r WHERE r.channelId = :channelId")
    int deleteByChannelId(@Param("channelId") Long channelId);
}
