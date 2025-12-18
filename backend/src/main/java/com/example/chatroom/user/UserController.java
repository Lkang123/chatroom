package com.example.chatroom.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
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
                    m.put("title", u.title != null ? u.title : "");
                    return m;
                })
                .toList();

        return Map.of("items", items);
    }
}
