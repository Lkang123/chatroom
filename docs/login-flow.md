# 登录流程与验证（JWT）

## 后端环境变量（必须）

- `JWT_SECRET`
  - **用途**：用于签发/验证 JWT 的密钥。
  - **要求**：足够长的随机字符串（建议 ≥ 32 字节）。
  - **示例**：`JWT_SECRET=6f3c9b2a1d8e4a7c9f0b1e2d3c4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1f2`
- `JWT_EXPIRATION_SECONDS`（可选）
  - **用途**：token 过期时间（秒）。
  - **默认值**：`86400`（1 天）。

### IntelliJ 设置方式

Run/Debug Configurations → 选择 `chatroom-backend` → `Environment variables`：

- `JWT_SECRET=...`
- （可选）`JWT_EXPIRATION_SECONDS=60`

修改后需要重启后端。

## 前端手动验证（推荐）

1. 启动后端：在 IntelliJ 运行 `backend`（确保端口 `8080`）。
2. 启动前端：`npm run dev`（默认端口 `3000`）。
3. 打开 `http://127.0.0.1:3000`，使用 `src/components/LoginPage.vue` 里的测试账号登录。
4. 打开浏览器 DevTools → Application → Local Storage：
   - 应存在 `token` 和 `user`。
5. 刷新页面：
   - 应保持登录态（会调用 `/auth/me` 验证）。
6. 过期验证（快速）：
   - 后端设置 `JWT_EXPIRATION_SECONDS=10` 重启 → 登录 → 等 10 秒后切换频道/加载消息。
   - 预期：前端 toast 提示“登录已过期，请重新登录”，并回到登录页。

## curl 验证（可选）

```bash
# 登录拿 token
curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alex@example.com","password":"123456"}'

# 将返回的 token 填到这里
TOKEN="paste-token-here"

curl -i http://localhost:8080/auth/me -H "Authorization: Bearer $TOKEN"
curl -i http://localhost:8080/channels -H "Authorization: Bearer $TOKEN"
curl -i http://localhost:8080/channels -H "Authorization: Bearer bad-token"
```

