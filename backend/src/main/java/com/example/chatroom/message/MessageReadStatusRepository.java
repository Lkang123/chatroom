package com.example.chatroom.message;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageReadStatusRepository extends JpaRepository<MessageReadStatus, Long> {

    boolean existsByMessageIdAndUserId(Long messageId, Long userId);

    Optional<MessageReadStatus> findByMessageIdAndUserId(Long messageId, Long userId);

    long countByMessageId(Long messageId);

    @Query("SELECT rs FROM MessageReadStatus rs JOIN FETCH rs.user WHERE rs.message.id = :messageId ORDER BY rs.readAt ASC")
    List<MessageReadStatus> findWithUserByMessageIdOrderByReadAtAsc(@Param("messageId") Long messageId);
}
