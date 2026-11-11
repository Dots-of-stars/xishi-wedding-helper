# 囍事帮

面向婚礼筹备场景的全栈管理系统，将任务协作、礼金账本、游戏主持助手和 AI 对话整合到同一个工作台。项目重点展示了 JWT 鉴权、角色隔离、AI Tool Calling、SSE 流式输出和 Docker 部署。

## 核心能力

- 多角色工作台：新郎、新娘、兄弟姐妹、父母和总管拥有不同入口与权限。
- JWT 无状态鉴权：由后端从 Token 中解析身份，不再信任前端传入的 `role`。
- 任务协作：按负责人隔离任务，支持状态筛选、临期提醒和移动端卡片布局。
- 礼金账本：仅父母角色可读写，AI 工具调用同样执行服务端权限校验。
- AI 智能助手：对接 DeepSeek，支持多角色 System Prompt、Tool Calling 和 SSE 流式回复。
- AI 智能导演：根据游戏、主持风格和新人故事生成婚礼主持词，并支持浏览器中文语音播报。
- 手机号能力：注册、验证码登录和手机号绑定，验证码按用途隔离并以哈希形式存储。
- 部署配置：Docker 多阶段构建、MySQL 8、Flyway、环境变量和容器健康检查。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot、Spring MVC、Spring WebFlux |
| AI | Spring AI、DeepSeek OpenAI-compatible API |
| 数据 | MySQL 8、Spring Data JPA、Flyway |
| 安全 | Spring Security、JWT、BCrypt |
| 前端 | 原生 HTML、CSS、JavaScript、Canvas、SSE、Speech Synthesis |
| 部署 | Docker、Docker Compose |

## 快速启动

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

访问 `http://localhost:8080`。应用首次启动时会由 Flyway 创建数据库表，并替换仍使用本地演示密码的预置账号。

### 3. 查看状态

```powershell
docker compose ps
docker compose logs -f app
```

健康检查接口：`GET /api/health`

## 本地开发

```powershell
./mvnw test
./mvnw spring-boot:run
```

本地运行需要 MySQL 8，也可以通过环境变量覆盖默认连接信息。`SMS_DEV_MODE=true` 时，验证码会出现在接口调试响应和服务日志中，禁止在公网环境开启。

## 主要路由

| 路由 | 说明 |
| --- | --- |
| `/` | 新春欢迎页 |
| `/select-role` | 身份选择与登录 |
| `/dashboard` | 按角色渲染的管理工作台 |
| `/api/auth/login` | 账号密码登录 |
| `/api/auth/register` | 注册 |
| `/api/ai/agent/stream` | 登录用户 AI 流式对话 |
| `/api/ai/host-script` | AI 生成婚礼主持词 |
| `/api/gifts` | 父母专属礼金账本 |
| `/api/tasks` | 按当前用户隔离的任务接口 |

## 安全设计

- JWT Payload 只保存身份声明，接口权限始终在后端重新校验。
- 密码使用 BCrypt，短信验证码也以哈希形式存储。
- 礼金、任务和 AI 工具均基于 `SecurityContext` 获取真实身份。
- CORS 来源可配置，默认不开放任意域名。
- 生产环境默认不返回短信调试验证码。
- Docker 应用容器使用非 root 用户运行。

## 测试

```powershell
./mvnw test
node --check src/main/resources/static/app.js
node --check src/main/resources/static/chat.js
```

测试覆盖任务与礼金服务、接口鉴权、JWT、AI Tool 权限和公开 AI 接口。

## 阿里云部署

详细步骤见 [DEPLOY_ALIYUN.md](DEPLOY_ALIYUN.md)。建议使用 ECS + Docker Compose，并通过 Nginx 和 HTTPS 域名对外访问，不要直接将数据库端口暴露到公网。

## 说明

这是一个用于学习和个人展示的完整项目。公网演示前请替换所有演示密码和密钥，并定期备份 MySQL 数据卷。
