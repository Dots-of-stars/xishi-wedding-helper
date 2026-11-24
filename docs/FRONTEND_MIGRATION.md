# Vue 3 前端迁移

## 当前阶段目标

前端已从三个独立 HTML 入口迁移为 Vue 3 单入口 SPA。首批迁移范围：

- 新春欢迎页。
- 身份选择页。
- 账号密码登录、注册和短信验证码登录。
- 自定义亲友身份。
- 受保护的工作台外壳。
- Refresh Cookie 恢复会话。
- 旧 `/select-role/`、`/dashboard/` 路径兼容。

任务、礼金、游戏和 AI 悬浮助手页面将在后续阶段继续组件化。旧 `app.js`、`chat.js` 暂留作迁移参考，不再作为页面入口。

## 目录职责

| 路径 | 职责 |
| --- | --- |
| `src/router/index.ts` | 路由表、鉴权守卫、尾斜杠规范化、旧路径兼容 |
| `src/stores/auth.ts` | Pinia 身份状态、单例 Refresh Promise、登录与退出 |
| `src/api/client.ts` | JSON 信封解包、超时、401 单次刷新重试 |
| `src/api/auth.ts` | 登录、注册、短信、会话和公开信息接口 |
| `src/views/WelcomeView.vue` | 欢迎页与公开迎宾助手 |
| `src/views/LoginView.vue` | 身份卡片、登录、注册和短信登录 |
| `src/views/DashboardView.vue` | 工作台外壳、角色菜单和任务数量联调 |

## 认证边界

- Access Token 只存在 Pinia 内存，不写入 `localStorage` 或 `sessionStorage`。
- Refresh Token 继续由后端写入 HttpOnly Cookie，路径为 `/api/auth`。
- 页面刷新时，路由守卫调用 `ensureSession()`，通过 Refresh Cookie 恢复会话。
- 多个请求同时遇到 401 时共享同一个刷新 Promise，刷新成功后业务请求只重试一次。
- 后端返回的 `role` 只用于界面展示和菜单选择，所有权限仍由服务端从数据库身份判断。

## 路由边界

- `/`：公开欢迎页。
- `/select-role`：公开身份选择页。
- `/dashboard`：需要认证的工作台。
- `/chat`：兼容旧收藏链接，重定向到 `/dashboard`。
- 尾斜杠 URL 会在 Router 守卫中规范化，避免重复路由和重定向循环。
- 未认证访问受保护页面时保留原始 `redirect`，登录成功后返回目标页面。

## 构建与验收

```powershell
cd frontend
npm run typecheck
npm run build
npm run baseline
```

浏览器 Smoke 需要临时 Refresh Cookie，只通过环境变量传入，不写入仓库：

```powershell
$env:SMOKE_BASE_URL="http://127.0.0.1:8080"
$env:SMOKE_REFRESH_COOKIE="<temporary-refresh-cookie>"
$env:SMOKE_EXPECTED_ROLE="SIBLING"
npm run smoke
```

验收内容包括：

- 欢迎页通过 Router 进入身份页，不发生整页刷新。
- 未登录访问 `/dashboard` 会跳回身份页。
- Refresh Cookie 能恢复登录。
- 刷新页面后仍保持登录。
- `authToken` 不存在于 `localStorage`。
- 旧尾斜杠路径会规范化。
