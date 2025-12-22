package com.example.chatroom.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Users", description = "用户相关接口")
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Operation(summary = "搜索用户（用于邀请/创建 DM）")
    @GetMapping
    public Map<String, Object> searchUsers(
            @RequestParam(name = "query", required = false) String query,
            Principal principal
    ) {
        Long currentUserId = principal == null ? null : Long.valueOf(principal.getName());

        List<Map<String, Object>> items = userRepository.searchByNameOrEmail(query).stream()
                .filter(u -> currentUserId == null || !u.id.equals(currentUserId))
                .limit(20)
                .map(u -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", u.id);
                    m.put("name", u.name);
                    m.put("email", u.email);
                    m.put("avatarUrl", u.avatarUrl != null ? u.avatarUrl : "");
                    m.put("avatarSeed", u.avatarSeed != null ? u.avatarSeed : "");
                    m.put("title", u.title != null ? u.title : "");
                    return m;
                })
                .toList();

        return Map.of("items", items);
    }

    @Operation(summary = "更新我的虚拟头像 Seed（DiceBear）")
    @PutMapping("/me/avatar-seed")
    public Map<String, Object> updateMyAvatarSeed(
            @RequestBody UpdateAvatarSeedRequest request,
            Principal principal
    ) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }

        Long userId = Long.valueOf(principal.getName());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));

        String nextSeed = request == null ? null : request.seed;
        if (nextSeed == null || nextSeed.trim().isEmpty()) {
            nextSeed = UUID.randomUUID().toString().replace("-", "");
        } else {
            nextSeed = nextSeed.trim();
            if (nextSeed.length() > 64) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "seed 太长");
            }
        }

        user.avatarSeed = nextSeed;
        userRepository.save(user);

        return Map.of("avatarSeed", user.avatarSeed);
    }

    public static class UpdateAvatarSeedRequest {
        public String seed;
    }
}
