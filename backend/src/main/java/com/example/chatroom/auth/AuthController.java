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
import java.util.HashMap;
import java.util.Map;

@Tag(name = "Auth", description = "认证相关接口")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误"));

        if (!passwordMatchesAndUpgradeIfLegacy(user, request.password)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误");
        }

        String token = jwtService.generateToken(user.id);

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("user", Map.of(
                "id", user.id,
                "name", user.name,
                "email", user.email,
                "role", user.role != null ? user.role.name() : "USER",
                "avatarUrl", user.avatarUrl != null ? user.avatarUrl : "",
                "title", user.title != null ? user.title : ""
        ));
        return response;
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

        Map<String, Object> response = new HashMap<>();
        response.put("id", user.id);
        response.put("name", user.name);
        response.put("email", user.email);
        response.put("role", user.role != null ? user.role.name() : "USER");
        response.put("avatarUrl", user.avatarUrl != null ? user.avatarUrl : "");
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
}
