# 囍事帮 · 婚礼家庭协作平台

一个面向婚礼筹备场景的多角色协作与 AI 工作台。项目围绕真实婚礼中的任务分派、家庭协作、礼金管理、现场互动和智能辅助展开，重点验证前后端分离、服务端权限边界、AI Tool Calling、SSE 流式交互和容器化部署。

> 设计原则：**前端可以负责体验，但不能成为权限边界；AI 可以提出动作，但不能决定自己是谁。**

## 项目定位

婚礼筹备通常横跨新人、双方父母、兄弟姐妹、总管和临时亲友，具有典型的多人协作与敏感数据场景：

- 不同角色看到的菜单和任务范围不同。
- 任务必须只对负责人可见、可修改。
- 礼金属于高敏感数据，只允许父母角色访问。
- 临时亲友需要低门槛注册，但不能通过注册获得高权限。
- 婚礼现场网络不稳定，AI 与实时交互必须支持错误恢复。
- 项目需要可重复构建、可验证迁移，而不是只能在本机手工启动。

囍事帮将这些问题收敛为一套可运行的全栈工程，而不是若干个互不关联的演示页面。

## 核心能力

| 模块 | 关键能力 |
| --- | --- |
| 身份与会话 | 账号密码、短信注册/登录、Access Token、Refresh Cookie、Token 版本吊销 |
| 多角色工作台 | 新人、父母、兄弟姐妹、管理员、自定义亲友拥有不同菜单与能力 |
| 任务协作 | 按成员隔离、状态流转、分页筛选、到期提醒、乐观更新与失败回滚 |
| 礼金管理 | 父母专属权限、服务端汇总、二次确认、CSV 导出、动态金额脱敏 |
| AI Agent | 多角色 Persona、DeepSeek 流式回复、SSE 心跳、取消、重连与逐字展示 |
| AI Tool Calling | 任务、游戏、礼金工具；ToolContext 可信身份与 Java 层二次鉴权 |
| 家庭动态 | 任务和礼金事件汇总，敏感金额不进入公共时间线 |
| 现场互动 | 游戏库、AI 主持词、浏览器中文语音播报 |
| 用户反馈 | 成员评分与建议、管理员集中查看、服务端限流 |
| 部署与观测 | Docker Compose、Nginx 同源入口、Actuator、Prometheus、Grafana |

## 技术架构

```mermaid
flowchart LR
    Browser["Vue 3 SPA"]
    Proxy["Nginx :80<br/>静态资源 + 同源代理"]
    App["Spring Boot :8080<br/>MVC + WebFlux"]
    Security["Spring Security<br/>JWT + BCrypt"]
    AI["Spring AI<br/>DeepSeek"]
    DB[("MySQL 8<br/>Flyway")]
    Redis[("Redis<br/>可选限流")]

    Browser -->|"HTTP(S) /"| Proxy
    Proxy -->|"/api"| App
    App --> Security
    App --> AI
    App --> DB
    App -.-> Redis
```

浏览器始终通过 Nginx 同源入口访问页面和 API。Vue 构建产物由 Nginx 提供，`/api` 反向代理至 Spring Boot，因此 Access Token、Refresh Cookie 和 SSE 都不依赖跨域配置。

### 技术栈

| 层级 | 技术 |
| --- | --- |
| 前端 | Vue 3、TypeScript、Vue Router、Pinia、Vite、Canvas |
| 后端 | Java 17、Spring Boot 4、Spring MVC、Spring WebFlux |
| 安全 | Spring Security、JWT、BCrypt、HttpOnly Cookie、Redis/内存限流 |
| AI | Spring AI、DeepSeek OpenAI-compatible API、Tool Calling、SSE |
| 数据 | MySQL 8、Spring Data JPA、Flyway |
| 测试 | JUnit 5、Mockito、MockMvc、Vitest、Playwright |
| 部署 | Docker、Docker Compose、Nginx、Caddy、cpolar 临时演示 |

## 关键设计

### 1. 服务端可信身份

Access Token 只携带成员 ID、Token 用途和版本号。每次请求由 `JwtAuthenticationFilter` 回查数据库，得到最新角色和显示名称，再写入 `SecurityContext`。

```text
JWT member_id
→ 数据库回查 Member
→ 校验 token_version
→ 构建 AuthenticatedMember
→ 保存 SecurityContext
→ Controller / Service 使用当前身份
```

前端 `localStorage.role` 只用于菜单和页面展示，不参与后端接口授权。

### 2. 任务所有权隔离

任务查询和变更只使用 `owner_member_id`：

```text
当前登录 member_id
+
task.owner_member_id
→ 所有权判断
```

创建任务时负责人由服务端身份确定，客户端不能指定任务归谁所有。更新和删除任务时，Service 再次比较任务所有者，越权返回 `403`。

### 3. Access Token 与 Refresh Token 分离

- Access Token 保存在 Pinia 内存，生命周期短。
- Refresh Token 保存在 `HttpOnly + SameSite=Strict` Cookie，JavaScript 不可读取。
- Refresh Token 单次消费并轮换；旧 Token 重放会吊销整个会话族。
- 退出登录递增 `token_version`，旧 Access/Refresh Token 同时失效。
- 刷新页面后通过 Refresh Cookie 自动恢复登录，不把长期凭证放入 localStorage。

### 4. AI Tool 权限边界

模型只能提出工具调用，不能修改服务端 `ToolContext`：

```text
Controller 读取可信身份
→ AiService 写入 ToolContext
→ 模型选择工具与普通业务参数
→ Java Tool 读取 ToolContext
→ 再次检查角色与资源所有权
→ 允许或抛出 401/403
```

公开迎宾助手没有注册任务、礼金和游戏工具；登录态 Agent 即使遭遇提示词注入，也必须通过 Java Tool 内部权限检查。

### 5. 同源部署与 SSE

- Nginx `try_files` 负责 Vue Router 的 SPA 路由回退。
- `/api` 由 Nginx 代理至 Docker 服务 `app:8080`，后端端口不直接暴露。
- `proxy_buffering off` 保证 token 和心跳实时到达浏览器。
- WebFlux `Flux<ServerSentEvent<?>>` 提供 token、心跳和流内错误事件。
- 前端支持空闲超时、指数退避、取消、断线重试和逐字展示。

## 安全设计

- 禁止公共注册创建父母、管理员等预置高权限角色。
- 短信验证码按 `REGISTER / LOGIN / BIND` 用途隔离，并以 BCrypt 哈希保存。
- 短信发送采用模糊响应，避免直接枚举手机号绑定状态。
- 登录、短信、公共 AI、成员 AI 和反馈接口均有限流。
- 公开新人信息对非预置真实姓名做遮罩。
- 生产环境启动时拒绝默认或弱 JWT 密钥。
- 全局异常统一返回 JSON，不向客户端暴露 Java 堆栈。
- Prometheus 默认不匿名开放，监控 Compose 才显式启用。

## 快速启动

### 环境要求

- Docker Desktop
- JDK 17（仅后端本地开发需要）
- Node.js 22（仅前端本地开发需要）

### 1. 配置环境变量

```powershell
Copy-Item .env.example .env
```

必须配置：

```text
MYSQL_ROOT_PASSWORD
MYSQL_PASSWORD
INITIAL_MEMBER_PASSWORD
JWT_SECRET
DEEPSEEK_API_KEY
```

不要提交真实 `.env`、数据库密码、JWT 密钥或第三方 API Key。

### 2. Docker Compose 启动

```powershell
docker compose up -d --build
```

访问：

```text
http://localhost
```

查看状态和日志：

```powershell
docker compose ps
docker compose logs -f app
```

停止服务但保留 MySQL 数据：

```powershell
docker compose down
```

> 不要执行 `docker compose down -v`，该命令会删除数据库数据卷。

### 3. 本地前后端分离开发

后端：

```powershell
.\mvnw.cmd spring-boot:run
```

前端：

```powershell
cd frontend
npm ci
npm run dev
```

开发入口：

```text
前端：http://localhost:5173
后端：http://localhost:8080
```

### 4. cpolar 临时公网演示

cpolar 只映射 Nginx 前端入口：

```powershell
cpolar http 80
```

不要映射后端 `8080`。页面和 API 从同一个公网域名进入，继续满足同源要求。

本地开发短信验证码只写入后端日志，不通过公开 API 返回：

```powershell
docker compose logs app | Select-String "Development SMS code"
```

## 测试与质量门禁

### 后端

```powershell
.\mvnw.cmd test
```

### 真实 MySQL 8 迁移

```powershell
powershell -ExecutionPolicy Bypass -File .\verify-mysql-migrations.ps1
```

验证内容包括历史迁移、表结构、索引、外键、种子数据和新版本脚本。

### 前端

```powershell
cd frontend
npm run typecheck
npm test
npm run build
npm run test:e2e
```

测试重点：

- JWT 身份回查与 `token_version` 失效。
- 任务 owner 隔离和礼金角色权限。
- AI Tool 在 Java 内部拒绝越权写入。
- Refresh Token 轮换与重放检测。
- SSE 分块解析、心跳、超时、重试和逐字展示。
- 手机侧栏、反馈弹窗、主题切换和 SPA 路由回退。

CI 将后端、MySQL 迁移、前端单测、类型检查、生产构建和 Playwright 分开执行。

## API 概览

| 路径 | 说明 |
| --- | --- |
| `/api/auth/login` | 账号密码登录 |
| `/api/auth/register` | 亲友账号注册 |
| `/api/auth/refresh` | Refresh Cookie 续签 |
| `/api/auth/session` | 读取当前成员资料 |
| `/api/tasks` | 当前成员任务 |
| `/api/gifts` | 父母礼金账本 |
| `/api/games` | 婚礼游戏库 |
| `/api/activity` | 家庭协作动态 |
| `/api/feedback` | 成员反馈与管理员查看 |
| `/api/ai/agent/stream` | 登录态 AI Agent SSE |
| `/api/ai/public-chat` | 公开迎宾助手 SSE |
| `/api/health` | 健康检查 |

完整契约见 [docs/API_CONTRACT.md](docs/API_CONTRACT.md)。

## 项目结构

```text
wedding-helper/
├── src/main/java/                     # Spring Boot 业务与安全逻辑
├── src/main/resources/
│   ├── application*.properties        # 环境配置
│   └── db/migration_mysql/            # Flyway MySQL 迁移
├── src/test/                          # 后端单元、接口与迁移测试
├── frontend/
│   ├── src/api/                       # API Client
│   ├── src/stores/                    # Pinia 状态
│   ├── src/composables/               # SSE、智能滚动等
│   ├── src/components/                # 业务与交互组件
│   ├── src/views/                     # SPA 页面
│   └── e2e/                           # Playwright 浏览器测试
├── docs/                              # 架构、API、测试、迁移与运维文档
├── deploy/                            # Nginx/Caddy/Prometheus/Grafana 配置
├── docker-compose*.yml
├── Dockerfile
└── frontend/Dockerfile
```

## 故障排查

| 现象 | 优先检查 |
| --- | --- |
| 页面正常，所有 `/api` 返回 404 | Nginx `location /api/`、`proxy_pass`、Spring 路由 |
| 登录返回 401 | 账号密码、登录限流、请求体 |
| 登录成功，业务接口返回 401 | Authorization、Access Token 过期、Refresh 失败 |
| 已登录接口返回 403 | 数据库角色、任务所有权 |
| 返回 429 | 登录、短信、AI 或反馈限流 |
| 返回 502 | app 容器未启动、重启或上游连接失败 |
| 返回 504 | AI、数据库或反向代理响应超时 |
| 页面路由刷新 404 | Nginx `try_files` |
| AI 一次性整段出现 | SSE 解析、响应式对象或前端展示队列 |

## 已知边界

- cpolar 仅用于临时演示，电脑离线或进程结束即失效。
- 生产短信需要接入真实供应商，本地控制台短信只用于开发。
- 当前实时 AI 使用 SSE；若后续增加双向联机游戏，应为游戏动作单独引入 WebSocket。
- 多实例部署需要 Redis 限流存储与真实监控告警配置。
- Prometheus/Grafana、对象存储和云备份需结合实际云账号完成最终配置。

## 文档

- [系统架构](docs/ARCHITECTURE.md)
- [API 契约](docs/API_CONTRACT.md)
- [测试策略](docs/TESTING.md)
- [数据库迁移](docs/DATABASE_MIGRATIONS.md)
- [前端迁移](docs/FRONTEND_MIGRATION.md)
- [体验策略](docs/EXPERIENCE.md)
- [性能基线](docs/PERFORMANCE.md)
- [上线与运维](docs/PRODUCTION_READINESS.md)
- [UI 优化记录](docs/UI-OPTIMIZATION.md)
