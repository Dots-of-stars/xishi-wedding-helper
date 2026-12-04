# 系统架构

## 总览

```mermaid
flowchart LR
    Browser["Vue 3 SPA<br/>Vue Router + Pinia"]
    Caddy["Caddy<br/>HTTPS + HSTS"]
    Nginx["Nginx<br/>静态资源 + /api 反向代理"]
    App["Spring Boot 4<br/>Spring MVC + WebFlux"]
    Security["Spring Security<br/>JWT + BCrypt + 限流"]
    AI["Spring AI<br/>DeepSeek"]
    MySQL[("MySQL 8<br/>Flyway 管理 Schema")]

    Redis[("Redis<br/>原子限流")]
    Prometheus["Prometheus / Grafana"]

    Browser -->|"同源 HTTPS"| Caddy
    Caddy --> Nginx
    Nginx -->|"HTTP /api"| App
    App --> Security
    App --> AI
    App --> MySQL
    App --> Redis
    Prometheus --> App
```

浏览器只访问一个同源入口。Nginx 提供 Vue 静态资源并代理 `/api`，因此 Refresh Cookie、Authorization Header 和 SSE 都无需跨域。

## 后端分层

| 层 | 职责 | 代表代码 |
| --- | --- | --- |
| Security | JWT 解析、数据库身份回读、限流、Refresh Cookie | `JwtAuthenticationFilter`、`AuthTokenService` |
| Controller | HTTP 契约、参数校验、从 SecurityContext 读取身份 | `TaskController`、`GiftController`、`AiController` |
| Service | 业务规则、资源所有权、AI Tool 权限校验 | `TaskService`、`GiftService`、`AiService` |
| Repository | Spring Data JPA 查询 | `TaskRepository`、`MemberRepository` |
| Database | MySQL 8，Flyway 顺序迁移 | `db/migration_mysql` |

JPA 与 Flyway 分离：Hibernate 不自动建表，数据库结构只由版本化迁移决定。

## 前端分层

| 层 | 职责 |
| --- | --- |
| Router | 公开/受保护路由、角色菜单权限、旧路径规范化 |
| Pinia Auth | 内存 Access Token、单例 Refresh、成员展示信息 |
| API Client | JSON 信封解包、超时、401 单次重试、SSE 原始流 |
| Domain Stores | 任务乐观更新、礼金汇总、游戏库 |
| Components | 任务、礼金、游戏、AI 助手、Canvas、角色页面 |
| Composables | SSE、智能滚动、共享倒计时 |

前端保存的角色仅用于显示。真正的权限边界在后端数据库身份和资源所有权。

## 登录与刷新时序

```mermaid
sequenceDiagram
    participant B as Browser
    participant N as Nginx
    participant A as AuthController
    participant DB as MySQL

    B->>N: POST /api/auth/login
    N->>A: proxy request
    A->>DB: username + BCrypt password
    A->>A: generate Access + Refresh JWT
    A-->>B: Access Token JSON
    A-->>B: Set-Cookie wedding_refresh (HttpOnly, SameSite=Strict)
```

页面刷新：

```mermaid
sequenceDiagram
    participant R as Router Guard
    participant S as Pinia Auth
    participant A as Spring Security

    R->>S: ensureSession()
    S->>A: POST /api/auth/refresh (Cookie)
    A-->>S: new Access Token + profile
    S->>A: GET /api/auth/session (Bearer)
    A-->>S: memberId + accessTokenExpiresAt
    S-->>R: authenticated
```

Access Token 不写入 localStorage。多个并发请求共享一个 Refresh Promise。

## SSE 时序

```mermaid
sequenceDiagram
    participant V as Vue Composable
    participant C as AiController
    participant AI as DeepSeek

    V->>C: fetch SSE + Authorization
    C-->>V: :connected
    C->>AI: prompt + tool definitions
    AI-->>C: token stream / tool request
    C->>C: execute authorized Java tool
    C-->>V: event: token
    C-->>V: event: token
    C-->>V: :heartbeat
    C-->>V: EOF
```

SSE 开始前错误使用普通 HTTP 4xx/5xx JSON；流开始后 HTTP 状态已经固定为 200，流内错误通过 `event: error` 返回。

前端将同一动画帧内的多个 token 合并为一次 Vue 更新，避免逐 token DOM 写入和强制布局。

## AI Tool 权限边界

1. `JwtAuthenticationFilter` 从数据库读取最新成员身份。
2. Controller 将可信 `memberId / role / displayName` 放入服务端 ToolContext。
3. 模型只能提出工具调用，不能修改 ToolContext。
4. Java Tool 内部再次检查角色和资源所有权。
5. 非父母调用礼金工具、修改他人任务都会抛出 403。

模型的自然语言拒绝只影响体验，不构成安全边界。

## 数据所有权

- `task.owner_member_id` 是任务权限字段。
- `owner_name` 只作为展示快照。
- 礼金接口和礼金 Tool 仅允许 `FATHER`、`MOTHER`。
- Token 中包含 `member_id` 和 `token_version`，每次请求回查数据库。
- 每个 Refresh Token 只消费一次；轮换后旧 Token 重放会吊销会话族并递增 `token_version`。
- 退出登录递增 `token_version`，旧 Access / Refresh Token 同时失效。
- 任务和礼金操作写入 `family_activity`；礼金动态金额脱敏。
- 生产限流使用 Redis Lua 原子窗口；本地默认内存存储。
- 登录成员反馈写入 `user_feedback`，管理员统一查看。

## 部署

```mermaid
flowchart TB
    Internet["Internet"]
    Web["web: Nginx"]
    Api["app: Spring Boot"]
    Db["db: MySQL 8"]
    Volume[("db_data volume")]

    Internet --> Web
    Web --> Api
    Api --> Db
    Db --> Volume
```

应用和数据库容器不直接暴露数据库端口；MySQL 数据通过命名卷持久化。

## 质量门禁

- 后端：JUnit 5、Mockito、MockMvc、Tool 权限测试。
- 数据库：真实 MySQL 8 全量 Flyway 迁移验证。
- 前端：Vitest 覆盖 API/Store/Composable 核心逻辑。
- E2E：Playwright 覆盖公开路由、登录、鉴权守卫和礼金角色权限。
- CI：后端、MySQL 迁移、前端单测、构建和 E2E 分开执行。
