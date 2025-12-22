package com.example.chatroom.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PasswordResetAppealRepository extends JpaRepository<PasswordResetAppeal, Long> {
    List<PasswordResetAppeal> findByStatusOrderByCreatedAtAsc(PasswordResetAppeal.Status status);
}
