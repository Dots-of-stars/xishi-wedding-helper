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
- 家庭动态时间线。
- AI 快捷提问、Web Speech 语音建任务和礼金 CSV 导出。
- 产品内意见反馈与管理员反馈查看。

任务、礼金、游戏中心、悬浮 AI 助手、新人 Canvas 背景和长辈模式都已组件化。旧的 `app.js`、`chat.js`、`auth-session.js` 和全局 `sse-client.js` 已删除，避免与 Vue 状态层和流式实现形成双轨。

## 目录职责

| 路径 | 职责 |
| --- | --- |
| `src/router/index.ts` | 路由表、鉴权守卫、尾斜杠规范化、旧路径兼容 |
| `src/stores/auth.ts` | Pinia 身份状态、单例 Refresh Promise、登录与退出 |
| `src/api/client.ts` | JSON 信封解包、超时、401 单次刷新重试 |
| `src/api/auth.ts` | 登录、注册、短信、会话和公开信息接口 |
| `src/views/WelcomeView.vue` | 欢迎页与公开迎宾助手 |
| `src/views/LoginView.vue` | 身份卡片、登录、注册和短信登录 |
| `src/views/DashboardView.vue` | 工作台外壳、角色菜单和嵌套路由 |
| `src/components/tasks/TaskPage.vue` | 任务统计、筛选、创建、乐观完成与共享倒计时 |
| `src/components/gifts/GiftLedger.vue` | 礼金汇总、提交确认和记录列表 |
| `src/components/games/GameCenter.vue` | 游戏库、主持词 SSE 与语音播报 |
| `src/components/activity/FamilyTimeline.vue` | 家庭任务与礼金协作动态 |
| `src/components/feedback/FeedbackWidget.vue` | 成员评分与意见提交 |
| `src/components/feedback/FeedbackReview.vue` | 管理员反馈查看 |
| `src/components/ai/ChatAssistant.vue` | 登录态悬浮 AI 助手与智能滚动 |
| `src/components/decor/FestiveCanvas.vue` | 新人专属 Canvas 粒子背景与性能降级 |
| `src/composables/useSseStream.ts` | 统一 SSE 解析、rAF 批处理、超时、取消和重试 |
| `src/composables/useSmartScroll.ts` | 接近底部才自动跟随，上翻不抢滚动 |
| `src/stores/ui.ts` | 持久化长辈模式 |

## 认证边界

- Access Token 只存在 Pinia 内存，不写入 `localStorage` 或 `sessionStorage`。
- Refresh Token 继续由后端写入 HttpOnly Cookie，路径为 `/api/auth`。
- 页面刷新时，路由守卫调用 `ensureSession()`，通过 Refresh Cookie 恢复会话。
- 多个请求同时遇到 401 时共享同一个刷新 Promise，刷新成功后业务请求只重试一次。
- SSE 请求显式发送 `Accept: text/event-stream`，避免被 JSON 默认 Accept 覆盖。
- 同一动画帧内收到的多个 token 合并为一次 Vue 更新。
- 后端返回的 `role` 只用于界面展示和菜单选择，所有权限仍由服务端从数据库身份判断。

## 路由边界

- `/`：公开欢迎页。
- `/select-role`：公开身份选择页。
- `/dashboard`：需要认证的工作台。
- `/chat`：兼容旧收藏链接，重定向到 `/dashboard`。
- 尾斜杠 URL 会在 Router 守卫中规范化，避免重复路由和重定向循环。
- 未认证访问受保护页面时保留原始 `redirect`，登录成功后返回目标页面。
- `/dashboard` 默认进入 `/dashboard/tasks`。
- `/dashboard/activity` 展示家庭协作动态。
- `/dashboard/feedback` 仅管理员可用。
- 礼金路由仅允许 `FATHER`、`MOTHER`；其他角色会被守卫送回任务页。

## 构建与验收

```powershell
cd frontend
npm run typecheck
npm run build
npm test
npm run test:e2e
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
- 任务能够创建并乐观更新为完成。
- 游戏中心能够加载数据库游戏并打开详情。
- 父母角色能够完成礼金二次确认和入账；其他角色无法进入礼金路由。
- 新人角色 Canvas 正常启动，长辈模式会停止并隐藏动画。
- 悬浮助手抽屉能够打开，真实 AI 回复可以流式写入。
- 家庭动态页面能够加载脱敏事件。
- 礼金账本支持 CSV 导出。
- 普通成员可提交反馈，管理员可查看反馈。
