package com.example.chatroom.channel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;

import java.util.List;

public interface ChannelInviteUsageRepository extends JpaRepository<ChannelInviteUsage, Long> {

    long countByInvite_Id(Long inviteId);

    @Query("SELECT ciu FROM ChannelInviteUsage ciu JOIN FETCH ciu.user WHERE ciu.invite.id = :inviteId ORDER BY ciu.usedAt DESC")
    List<ChannelInviteUsage> findWithUserByInviteId(@Param("inviteId") Long inviteId);

    @Modifying
    @Query("DELETE FROM ChannelInviteUsage ciu WHERE ciu.invite.id IN :inviteIds")
    int deleteByInviteIds(@Param("inviteIds") List<Long> inviteIds);
}
