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
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

@Tag(name = "Auth", description = "认证相关接口")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PasswordResetAppealRepository appealRepository;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            PasswordResetAppealRepository appealRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.appealRepository = appealRepository;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "邮箱未注册"));

        if (!passwordMatchesAndUpgradeIfLegacy(user, request.password)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误");
        }

        if (user.status != User.Status.ONLINE) {
            user.status = User.Status.ONLINE;
            userRepository.save(user);
        }

        user = ensureAvatarSeed(user);

        String token = jwtService.generateToken(user.id);

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("user", Map.of(
                "id", user.id,
                "name", user.name,
                "email", user.email,
                "role", user.role != null ? user.role.name() : "USER",
                "avatarUrl", user.avatarUrl != null ? user.avatarUrl : "",
                "avatarSeed", user.avatarSeed != null ? user.avatarSeed : "",
                "title", user.title != null ? user.title : ""
        ));
        return response;
    }

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody RegisterRequest request) {
        if (isBlank(request.email) || isBlank(request.password) || isBlank(request.name)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "姓名、邮箱和密码不能为空");
        }
        if (request.password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码至少 6 位");
        }
        if (userRepository.findByEmail(request.email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "邮箱已被注册");
        }

        User user = new User();
        user.name = request.name.trim();
        user.email = request.email.trim().toLowerCase();
        user.password = passwordEncoder.encode(request.password);
        user.status = User.Status.ONLINE;
        user = userRepository.save(user);

        user = ensureAvatarSeed(user);

        String token = jwtService.generateToken(user.id);
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("user", Map.of(
                "id", user.id,
                "name", user.name,
                "email", user.email,
                "role", user.role != null ? user.role.name() : "USER",
                "avatarUrl", user.avatarUrl != null ? user.avatarUrl : "",
                "avatarSeed", user.avatarSeed != null ? user.avatarSeed : "",
                "title", user.title != null ? user.title : ""
        ));
        return response;
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Map<String, Object> logout(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
        Long userId = Long.valueOf(principal.getName());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (user.status != User.Status.OFFLINE) {
            user.status = User.Status.OFFLINE;
            userRepository.save(user);
        }
        return Map.of("message", "已退出");
    }

    @Operation(summary = "提交找回申诉")
    @PostMapping("/password-reset-appeals")
    public Map<String, Object> submitPasswordResetAppeal(@RequestBody PasswordResetAppealRequest request) {
        if (isBlank(request.email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "邮箱不能为空");
        }

        String email = request.email.trim().toLowerCase();
        userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "邮箱未注册"));

        PasswordResetAppeal appeal = new PasswordResetAppeal();
        appeal.email = email;
        appeal.reason = isBlank(request.reason) ? null : request.reason.trim();
        appealRepository.save(appeal);

        return Map.of("message", "申诉已提交，请等待管理员处理");
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Map<String, Object> getCurrentUser(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }

        Long userId = Long.valueOf(principal.getName());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));

        user = ensureAvatarSeed(user);

        Map<String, Object> response = new HashMap<>();
        response.put("id", user.id);
        response.put("name", user.name);
        response.put("email", user.email);
        response.put("role", user.role != null ? user.role.name() : "USER");
        response.put("avatarUrl", user.avatarUrl != null ? user.avatarUrl : "");
        response.put("avatarSeed", user.avatarSeed != null ? user.avatarSeed : "");
        response.put("title", user.title != null ? user.title : "");
        return response;
    }

    private boolean passwordMatchesAndUpgradeIfLegacy(User user, String rawPassword) {
        if (user.password == null) return false;

        boolean isBcrypt = user.password.startsWith("$2a$") || user.password.startsWith("$2b$") || user.password.startsWith("$2y$");
        if (isBcrypt) {
            return passwordEncoder.matches(rawPassword, user.password);
        }

        if (user.password.equals(rawPassword)) {
            user.password = passwordEncoder.encode(rawPassword);
            userRepository.save(user);
            return true;
        }

        return false;
    }

    public static class LoginRequest {
        public String email;
        public String password;
    }

    public static class RegisterRequest {
        public String name;
        public String email;
        public String password;
    }

    public static class PasswordResetAppealRequest {
        public String email;
        public String reason;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private User ensureAvatarSeed(User user) {
        if (user == null) return null;
        if (!isBlank(user.avatarSeed)) return user;
        user.avatarSeed = UUID.randomUUID().toString().replace("-", "");
        return userRepository.save(user);
    }
}
