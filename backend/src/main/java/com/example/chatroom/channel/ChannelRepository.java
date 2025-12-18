package com.example.chatroom.channel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChannelRepository extends JpaRepository<Channel, Long> {

    Optional<Channel> findByUniqueKey(String uniqueKey);

    @Query("SELECT c FROM Channel c WHERE c.visibility IS NULL OR c.visibility = 'PUBLIC' ORDER BY c.id ASC")
    List<Channel> findAllPublic();

    @Query("SELECT cm.channel FROM ChannelMember cm JOIN cm.channel c WHERE cm.user.id = :userId ORDER BY c.id ASC")
    List<Channel> findAllPrivateForUser(@Param("userId") Long userId);

    @Query("SELECT c FROM Channel c LEFT JOIN FETCH c.createdBy WHERE c.id = :id")
    Optional<Channel> findByIdWithCreatedBy(@Param("id") Long id);

    @Query("SELECT c.createdBy.id FROM Channel c WHERE c.id = :id")
    Long findCreatedByUserId(@Param("id") Long id);
}
