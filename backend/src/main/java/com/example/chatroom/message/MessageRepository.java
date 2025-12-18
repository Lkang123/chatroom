package com.example.chatroom.message;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
}
