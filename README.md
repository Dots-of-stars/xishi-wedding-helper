# 囍事帮

前后端分离的婚礼筹备管理系统。Spring Boot 提供 JWT 鉴权 API，Vue 3 单页应用独立构建和部署。项目重点展示 JWT、角色隔离、AI Tool Calling、SSE 流式输出、前端状态管理、反向代理和 Docker 部署。

## 核心能力

- 多角色工作台：新郎、新娘、兄弟姐妹、父母和管理员拥有不同入口与权限。
- JWT 无状态鉴权：由后端从 Token 中解析身份，不再信任前端传入的 `role`。
- 任务协作：按负责人隔离任务，支持状态筛选、临期提醒和移动端卡片布局。
- 礼金账本：仅父母角色可读写，AI 工具调用同样执行服务端权限校验。
- AI 智能助手：对接 DeepSeek，支持多角色 System Prompt、Tool Calling 和 SSE 流式回复。
- 新人动态背景：GROOM / BRIDE 专属 Canvas 粒子、心形汇聚、花瓣与蝴蝶动画。
- 长辈模式：放大字号与点击热区，并自动关闭高成本动画。
- SSE 使用 `token / error` 命名事件和 `:connected / :heartbeat` 注释帧，配合前端指数退避重试，提升移动网络稳定性。
- AI 智能导演：根据游戏、主持风格和新人故事生成婚礼主持词，并支持浏览器中文语音播报。
- 手机号能力：注册、验证码登录和手机号绑定，验证码按用途隔离并以哈希形式存储。
- 部署配置：Docker 多阶段构建、MySQL 8、Flyway、环境变量和容器健康检查。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot、Spring MVC、Spring WebFlux、REST API |
| AI | Spring AI、DeepSeek OpenAI-compatible API |
| 数据 | MySQL 8、Spring Data JPA、Flyway |
| 安全 | Spring Security、JWT、BCrypt |
| 前端 | Vue 3、TypeScript、Vue Router、Pinia、Vite、SSE、Canvas、Speech Synthesis |
| 部署 | Docker、Docker Compose |

## 项目结构

```text
wedding-helper/
├── src/                  # Spring Boot 后端，仅提供 /api/**
├── frontend/             # Vue 3 单入口前端
│   ├── src/
│   │   ├── api/          # 统一 API Client 与错误解析
│   │   ├── router/       # SPA 路由与鉴权守卫
│   │   ├── stores/       # Pinia 认证状态
│   │   └── views/        # 欢迎、身份、工作台页面
│   ├── nginx.conf        # SPA fallback 与 API 代理
│   └── Dockerfile
├── Dockerfile            # 后端多阶段构建
└── docker-compose.yml    # frontend + backend + MySQL
```

开发环境中 Vite 将 `/api` 代理到 Spring Boot，生产环境由前端 Nginx 代理 `/api`。Cookie 和 SSE 始终保持同源，避免跨站 Cookie 与流式代理问题。

## 快速启动

### 一键启动本机分离架构

Windows 下直接执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\start-project.ps1
```

脚本会构建最新后端和独立前端、复用现有 MySQL 数据、启动 `web + app + db` 三个容器，并输出电脑与手机访问地址。

停止服务：

```powershell
powershell -ExecutionPolicy Bypass -File .\stop-project.ps1
```

该命令不会删除 MySQL 数据卷。

### 1. 准备环境变量

```powershell
Copy-Item .env.example .env
```

打开 `.env`，至少填写以下变量：

- `MYSQL_ROOT_PASSWORD`
- `MYSQL_PASSWORD`
- `INITIAL_MEMBER_PASSWORD`
- `JWT_SECRET`
- `DEEPSEEK_API_KEY`（需要 AI 功能时）

公网部署还应收紧 `CORS_ALLOWED_ORIGINS`，并配置真实短信网关。`.env` 已被 Git 和 Docker 构建上下文忽略。

### 2. 启动服务

```powershell
docker compose up -d --build
```

访问 `http://localhost`。前端、后端和 MySQL 会分别以 `web`、`app`、`db` 服务启动。

### 3. 查看状态

```powershell
docker compose ps
docker compose logs -f web app
```

健康检查接口：`GET /api/health`

## 前后端开发

终端一启动后端：

```powershell
./mvnw spring-boot:run
```

终端二启动前端：

```powershell
cd frontend
npm install
npm run dev
```

前端地址为 `http://localhost:5173`，Vite 自动代理到 `http://localhost:8080`。如果后端地址不同：

```powershell
$env:VITE_API_PROXY_TARGET="http://127.0.0.1:8081"
npm run dev
```

本地运行需要 MySQL 8，也可以通过环境变量覆盖默认连接信息。`SMS_DEV_MODE=true` 时，验证码会出现在接口调试响应和服务日志中，禁止在公网环境开启。

## 主要路由

| 路由 | 说明 |
| --- | --- |
| 前端 `/` | 新春欢迎页 |
| 前端 `/select-role` | 身份选择、密码登录、注册和短信登录 |
| 前端 `/dashboard` | 受保护的角色化工作台 |
| 旧 `/select-role/`、`/dashboard/` | 自动规范化为无尾斜杠路径 |
| `/api/auth/login` | 账号密码登录 |
| `/api/auth/register` | 注册 |
| `/api/auth/refresh` | 使用 HttpOnly Cookie 刷新 Access Token |
| `/api/auth/logout` | 退出并使旧 Token 失效 |
| `/api/auth/session` | 获取当前登录身份 |
| `/api/ai/agent/stream` | 登录用户 AI 流式对话 |
| `/api/ai/host-script` | AI 生成婚礼主持词 |
| `/api/gifts` | 父母专属礼金账本 |
| `/api/games` | 登录用户可用的婚礼游戏库 |
| `/api/tasks` | 按当前用户隔离的任务接口，可选 `page/size` 分页 |

任务分页、礼金汇总、会话字段与错误格式见 [docs/API_CONTRACT.md](docs/API_CONTRACT.md)。

## 安全设计

- Access Token 有效期 15 分钟且只保存在页面内存中，Refresh Token 使用 HttpOnly Cookie。
- 每次认证都会读取数据库中的最新角色、显示姓名和 `token_version`，退出后旧 Token 立即失效。
- 密码使用 BCrypt，短信验证码也以哈希形式存储。
- 礼金、任务和 AI 工具均基于 `SecurityContext` 获取真实身份。
- 任务归属使用 `owner_member_id`，姓名只作为展示快照。
- CORS 来源可配置，默认不开放任意域名。
- 公开注册仅支持兄弟姐妹和普通亲友，核心角色账号只能由系统预置。
- AI、登录和短信接口提供 IP、账号或手机号维度的服务端限流。
- 生产环境默认不返回短信调试验证码。
- Docker 应用容器使用非 root 用户运行。

## 测试

```powershell
./mvnw test
cd frontend
npm run build
```

测试覆盖任务与礼金服务、接口鉴权、JWT、AI Tool 权限和公开 AI 接口。

前端类型检查和构建：

```powershell
cd frontend
npm run typecheck
npm run build
```

真实 MySQL 8 迁移验证：

```powershell
powershell -ExecutionPolicy Bypass -File .\verify-mysql-migrations.ps1
```

该脚本使用一次性 MySQL 容器验证全部 Flyway 脚本、表结构、索引、外键和预置数据，不会操作现有业务数据库。迁移版本约定见 [docs/DATABASE_MIGRATIONS.md](docs/DATABASE_MIGRATIONS.md)。

前端性能基线：

```powershell
cd frontend
npm run baseline
```

基线结果与 Vue 重构前后对比见 [docs/PERFORMANCE.md](docs/PERFORMANCE.md)。

前端架构和迁移边界见 [docs/FRONTEND_MIGRATION.md](docs/FRONTEND_MIGRATION.md)。

SSE、智能滚动、Canvas 降级和长辈模式策略见 [docs/EXPERIENCE.md](docs/EXPERIENCE.md)。

## 阿里云部署

详细步骤见 [DEPLOY_ALIYUN.md](DEPLOY_ALIYUN.md)。建议使用 ECS + Docker Compose，并通过 Nginx 和 HTTPS 域名对外访问，不要直接将数据库端口暴露到公网。

## 说明

这是一个用于学习和个人展示的完整项目。公网演示前请替换所有演示密码和密钥，并定期备份 MySQL 数据卷。
