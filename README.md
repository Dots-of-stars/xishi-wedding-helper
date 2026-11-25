# 囍事帮

面向婚礼筹备场景的多角色协作系统。后端使用 Spring Boot、Spring Security、Spring AI 和 MySQL，前端使用 Vue 3、TypeScript、Vue Router、Pinia 与 Vite，通过 Docker Compose 完成一键部署。

项目不只展示页面，还重点处理了真实业务中的权限隔离、AI Tool Calling、流式响应、移动端体验和数据库迁移。

## 核心亮点

- **真实权限边界**：JWT 只携带成员 ID 和版本，后端每次请求回查数据库角色；前端角色不参与接口授权。
- **多角色工作台**：新人、兄弟姐妹、父母、管理员和亲友拥有不同菜单、任务范围和页面能力。
- **AI Agent**：DeepSeek 支持多角色 System Prompt、Tool Calling 和 SSE 流式回复。
- **AI Tool 二次鉴权**：模型不能修改服务端 ToolContext；礼金、任务工具在 Java 内部再次校验角色和数据所有权。
- **流式体验优化**：token 按 `requestAnimationFrame` 批量提交，支持心跳、空闲超时、取消、指数退避和智能滚动。
- **移动端优先**：任务卡片自适应网格、倒计时横幅、长辈模式、悬浮 AI 助手。
- **家庭动态**：任务完成和礼金登记自动汇总，礼金金额脱敏。
- **低门槛输入**：AI 快捷提问、语音创建任务、礼金 CSV 导出。
- **生产级限流**：默认内存、生产 Redis，多实例共享原子限流窗口。
- **反馈闭环**：成员产品内提交评分与建议，管理员集中查看。
- **可观测性**：Actuator、Prometheus、Grafana、Redis Exporter 与日志轮转。
- **可恢复性**：MySQL 自动备份、恢复脚本和真实恢复演练。
- **新人 Canvas 背景**：新郎银白粒子汇聚心形，新娘粉色花瓣与蝴蝶；支持设备密度、帧率和动画偏好降级。
- **数据库可信迁移**：Flyway 历史版本不可变，真实 MySQL 8 全量迁移验证。
- **完整质量门禁**：JUnit、Vitest、Playwright、GitHub Actions。

## 架构

```mermaid
flowchart LR
    Browser["Vue 3 SPA"] --> Caddy["Caddy HTTPS"]
    Caddy --> Nginx["Nginx 同源入口"]
    Nginx --> API["Spring Boot /api"]
    API --> Security["JWT + Spring Security"]
    API --> AI["Spring AI / DeepSeek"]
    API --> MySQL[("MySQL 8 + Flyway")]
    API --> Redis[("Redis 限流")]
    Prometheus["Prometheus"] --> API
    Grafana["Grafana"] --> Prometheus
```

详细鉴权、SSE、Tool Calling 与部署时序见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 功能

### 认证与角色

- 账号密码登录。
- 手机号验证码注册、登录和绑定。
- Access Token 仅保存在 Pinia 内存。
- Refresh Token 使用 HttpOnly、SameSite=Strict Cookie。
- 页面刷新自动续签。
- 退出后递增 `token_version`，使旧 Token 立即失效。
- 旧 `/select-role/`、`/dashboard/`、`/chat` 链接兼容。

### 任务

- 按 `owner_member_id` 隔离任务。
- 状态筛选、统计、创建、乐观完成。
- 24 小时内到期任务红色横幅。
- 全站共享一个倒计时时钟。
- 完成后局部更新，失败自动回滚。

### 礼金

- 仅 `FATHER`、`MOTHER` 可进入。
- 后端计算总额和笔数。
- 提交前二次确认。
- Controller 和 AI Tool 都执行服务端角色校验。

### 游戏与 AI 主持词

- 游戏库来自 MySQL。
- 支持欢快、走心、唯美三种主持风格。
- 支持新人故事输入和 SSE 主持词生成。
- 浏览器中文语音播报。

### 体验

- 悬浮 AI 助手抽屉。
- 流式文本智能滚动，上翻历史不抢滚动位置。
- 长辈模式持久化，字号和点击热区增大，动画停止。
- Canvas 在页面隐藏、减少动画偏好和长辈模式下降级。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 4、Spring MVC、Spring WebFlux |
| AI | Spring AI、DeepSeek OpenAI-compatible API、Tool Calling、SSE |
| 数据 | MySQL 8、Spring Data JPA、Flyway |
| 安全 | Spring Security、JWT、BCrypt、HttpOnly Refresh Cookie |
| 前端 | Vue 3、TypeScript、Vue Router、Pinia、Vite、Canvas |
| 测试 | JUnit 5、Mockito、MockMvc、Vitest、Playwright |
| 部署 | Docker、Docker Compose、Nginx |

## 项目结构

```text
wedding-helper/
├── src/main/java/                   # Spring Boot API
├── src/main/resources/db/           # Flyway MySQL 迁移
├── src/test/                        # 后端单元与接口测试
├── frontend/
│   ├── src/api/                     # API Client 与领域接口
│   ├── src/stores/                  # Pinia 状态
│   ├── src/composables/             # SSE、倒计时、智能滚动
│   ├── src/components/              # 任务、礼金、游戏、AI、Canvas
│   ├── src/views/                   # 欢迎、登录、工作台外壳
│   ├── e2e/                         # Playwright E2E
│   └── scripts/                     # 性能基线与真实环境 Smoke
├── docs/                            # 架构、API、性能、迁移文档
├── .github/workflows/ci.yml         # CI 质量门禁
└── docker-compose.yml
```

## 一键启动

### 前置要求

- Docker Desktop
- `.env` 文件

```powershell
Copy-Item .env.example .env
```

至少配置：

- `MYSQL_ROOT_PASSWORD`
- `MYSQL_PASSWORD`
- `INITIAL_MEMBER_PASSWORD`
- `JWT_SECRET`
- `DEEPSEEK_API_KEY`：使用真实 AI 时必填

Windows 一键启动：

```powershell
powershell -ExecutionPolicy Bypass -File .\start-project.ps1
```

停止服务：

```powershell
powershell -ExecutionPolicy Bypass -File .\stop-project.ps1
```

停止命令不会删除 MySQL 数据卷。不要随意执行 `docker compose down -v`。

生产环境入口：

```text
http://localhost
```

本机分离开发时，前端为 `http://localhost:5173`，后端为 `http://localhost:8080`。

## 主要路由

| 路径 | 说明 |
| --- | --- |
| `/` | 新春欢迎页 |
| `/select-role` | 身份选择、登录、注册和短信登录 |
| `/dashboard/tasks` | 任务管理 |
| `/dashboard/activity` | 家庭动态时间线 |
| `/dashboard/gifts` | 父母礼金账本 |
| `/dashboard/games` | 游戏中心与 AI 主持词 |
| `/dashboard/feedback` | 管理员用户反馈查看 |
| `/api/auth/*` | 登录、刷新、退出、会话 |
| `/api/tasks` | 当前成员任务 |
| `/api/gifts` | 父母礼金账本 |
| `/api/games` | 婚礼游戏库 |
| `/api/activity` | 家庭协作动态 |
| `/api/feedback` | 成员反馈提交与管理员查看 |
| `/api/ai/agent/stream` | 登录态 AI SSE |
| `/api/ai/host-script` | AI 主持词 SSE |

完整接口契约见 [docs/API_CONTRACT.md](docs/API_CONTRACT.md)。

## 测试

### 后端

```powershell
./mvnw test
```

当前结果：

```text
62 tests
61 passed
1 MySQL integration test skipped by default
```

### 真实 MySQL 8 迁移

```powershell
powershell -ExecutionPolicy Bypass -File .\verify-mysql-migrations.ps1
```

迁移约定见 [docs/DATABASE_MIGRATIONS.md](docs/DATABASE_MIGRATIONS.md)。

### 前端单元测试

```powershell
cd frontend
npm test
npm run test:coverage
```

当前结果：

```text
13 test files
20 tests passed
Core logic line coverage: 68.57%
```

### Playwright E2E

```powershell
cd frontend
npm run test:e2e
```

当前结果：

```text
12 E2E tests passed
```

覆盖欢迎页 Router、无登录拦截、登录、角色权限、家庭动态、CSV、用户反馈、新人主题和手机抽屉导航。

### 构建与类型检查

```powershell
cd frontend
npm run typecheck
npm run build
```

### 真实环境浏览器 Smoke

需要临时 Refresh Cookie，凭据只通过环境变量传入：

```powershell
$env:SMOKE_BASE_URL="http://127.0.0.1:8080"
$env:SMOKE_REFRESH_COOKIE="<temporary-cookie>"
$env:SMOKE_EXPECTED_ROLE="GROOM"
$env:SMOKE_EXPECT_CANVAS="true"
$env:SMOKE_EXPECT_AI="true"
npm run smoke
```

覆盖登录恢复、任务创建与完成、游戏详情、礼金、Canvas、长辈模式、AI 抽屉和真实流式回复。

## 性能

已完成 Vue 重构前、阶段 1、阶段 2、阶段 3 的可重复基线。

| 指标 | Before | 当前 Vue |
| --- | ---: | ---: |
| 欢迎页桌面 Load | 85.6 ms | 63.8 ms |
| 身份页桌面 Load | 87.4 ms | 45.6 ms |
| 欢迎页手机 Load | 352.0 ms | 155.2 ms |
| `dist` gzip | 39,297 B | 96,770 B |
| 页面入口 | 3 个 HTML | 1 个 HTML |

初始体积增加来自 Vue、Router、Pinia 和新业务组件，但页面改为按路由懒加载。完整数据与测量方法见 [docs/PERFORMANCE.md](docs/PERFORMANCE.md)，SSE、Canvas 和长辈模式策略见 [docs/EXPERIENCE.md](docs/EXPERIENCE.md)。

重新生成基线：

```powershell
cd frontend
npm run baseline
```

## 安全设计

- 后端从 `SecurityContext` 获取真实身份。
- 任务权限只使用 `owner_member_id`。
- 礼金权限在 Controller 和 Tool 内部双重校验。
- JWT 每次请求检查数据库 `token_version`。
- Access Token 不存 localStorage。
- Refresh Cookie 使用 HttpOnly、SameSite=Strict、限制 Path。
- 短信验证码按用途隔离并以 BCrypt 哈希保存。
- 登录、短信、公共 AI 和成员 AI 接口均有限流。
- 全局异常不向客户端暴露 Java 堆栈。
- 生产环境要求 HTTPS 和 `JWT_REFRESH_COOKIE_SECURE=true`。

## CI

[.github/workflows/ci.yml](.github/workflows/ci.yml) 包含：

1. 后端 JUnit/Mockito/MockMvc 测试。
2. MySQL 8 Service Container + Flyway 全量迁移。
3. 前端 TypeScript、Vitest、覆盖率与生产构建。
4. Playwright Chromium E2E。

## 已知限制

- 真实短信供应商、正式域名、DNS、ECS 和证书验证依赖实际外部账号。
- Prometheus 告警规则和 OSS 备份任务仍需按实际云账号配置。
- Canvas 帧率和 SSE 质量仍主要依赖浏览器基线，尚未接入前端 RUM。

## 文档

- [架构](docs/ARCHITECTURE.md)
- [测试策略](docs/TESTING.md)
- [API 契约](docs/API_CONTRACT.md)
- [前端迁移](docs/FRONTEND_MIGRATION.md)
- [体验策略](docs/EXPERIENCE.md)
- [性能基线](docs/PERFORMANCE.md)
- [数据库迁移](docs/DATABASE_MIGRATIONS.md)
- [上线与运维 Runbook](docs/PRODUCTION_READINESS.md)
- [阿里云部署](DEPLOY_ALIYUN.md)
