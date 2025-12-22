package com.example.chatroom.auth;

import com.example.chatroom.user.User;
import com.example.chatroom.user.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Auth Admin", description = "管理员重置申诉处理")
@RestController
@RequestMapping("/admin/password-reset-appeals")
public class PasswordResetAdminController {

    private final PasswordResetAppealRepository appealRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordResetAdminController(
            PasswordResetAppealRepository appealRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appealRepository = appealRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Operation(summary = "获取申诉列表")
    @GetMapping
    public List<PasswordResetAppeal> listAppeals(
            @RequestParam(value = "status", required = false) PasswordResetAppeal.Status status,
            Principal principal
    ) {
        ensureAdmin(principal);
        if (status == null) {
            return appealRepository.findAll();
        }
        return appealRepository.findByStatusOrderByCreatedAtAsc(status);
    }

    @Operation(summary = "处理申诉")
    @PostMapping("/{id}/resolve")
    public Map<String, Object> resolveAppeal(
            @PathVariable("id") Long id,
            @RequestBody ResolveRequest request,
            Principal principal
    ) {
        User admin = ensureAdmin(principal);
        PasswordResetAppeal appeal = appealRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "申诉不存在"));

        if (appeal.status != PasswordResetAppeal.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "申诉已处理");
        }

        String action = request != null && request.action != null ? request.action.trim().toLowerCase() : "reset";
        if ("reject".equals(action)) {
            appeal.status = PasswordResetAppeal.Status.REJECTED;
            appeal.resolvedAt = Instant.now();
            appeal.resolvedByUserId = admin.id;
            appealRepository.save(appeal);
            return Map.of("message", "已拒绝");
        }

        User user = userRepository.findByEmail(appeal.email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));

        String tempPassword = generateTempPassword();
        user.password = passwordEncoder.encode(tempPassword);
        userRepository.save(user);

        appeal.status = PasswordResetAppeal.Status.RESOLVED;
        appeal.resolvedAt = Instant.now();
        appeal.resolvedByUserId = admin.id;
        appeal.tempPassword = tempPassword;
        appealRepository.save(appeal);

        return Map.of(
                "message", "已重置",
                "tempPassword", tempPassword
        );
    }

    private User ensureAdmin(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
        Long userId = Long.valueOf(principal.getName());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (user.role != User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "需要管理员权限");
        }
        return user;
    }

    private String generateTempPassword() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    public static class ResolveRequest {
        public String action;
    }
}
