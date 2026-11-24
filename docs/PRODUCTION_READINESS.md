# 上线与运维 Runbook

## 目标架构

```text
Internet
  -> Caddy 80/443（自动 HTTPS）
  -> web Nginx
  -> app Spring Boot
  -> MySQL + Redis

Prometheus -> app /actuator/prometheus + redis-exporter
Grafana    -> Prometheus
```

`app` 和 `web` 的宿主机端口只绑定 `127.0.0.1`，公网只开放 Caddy 的 80/443。

## 上线前必须准备

- 已备案并解析到 ECS 的域名
- DeepSeek API Key
- 真实短信网关地址和 Token
- 强 MySQL、Redis、JWT、预置密码
- 阿里云安全组开放 22、80、443

## 生产启动

```bash
cp .env.production.example .env
nano .env
```

至少填写：

- `MYSQL_ROOT_PASSWORD`
- `MYSQL_PASSWORD`
- `INITIAL_MEMBER_PASSWORD`
- `JWT_SECRET`
- `DEEPSEEK_API_KEY`
- `DOMAIN`
- `REDIS_PASSWORD`
- `SMS_HTTP_ENDPOINT`
- `SMS_HTTP_TOKEN`
- `GRAFANA_ADMIN_PASSWORD`

启动完整生产与监控栈：

```bash
docker compose \
  -f docker-compose.yml \
  -f docker-compose.prod.yml \
  -f docker-compose.observability.yml \
  up -d --build
```

检查：

```bash
docker compose \
  -f docker-compose.yml \
  -f docker-compose.prod.yml \
  -f docker-compose.observability.yml \
  ps

curl https://${DOMAIN}/api/health
curl http://127.0.0.1:8080/actuator/health
curl http://127.0.0.1:8080/actuator/prometheus | head
```

## HTTPS 与 Cookie

Caddy 使用 [deploy/Caddyfile](../deploy/Caddyfile) 自动申请和续期证书。

生产 Compose 固定：

- `JWT_REFRESH_COOKIE_SECURE=true`
- `SMS_DEV_MODE=false`
- `RATE_LIMIT_STORE=redis`
- `RATE_LIMIT_TRUST_FORWARDED_HEADERS=true`

登录后检查 Set-Cookie：

```bash
curl -i -X POST https://${DOMAIN}/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"groom","password":"你的密码"}'
```

Cookie 必须包含 `HttpOnly`、`Secure`、`SameSite=Strict`。

## Redis 分布式限流

本地默认 `RATE_LIMIT_STORE=memory`，无需 Redis。

生产使用 Redis Lua 原子窗口。当前验证结果：

```text
首次请求：1（允许）
超过限制：0（拒绝）
```

Redis 数据卷为 `redis_data`，开启 AOF。

## 监控

Prometheus 和 Grafana 仅绑定宿主机回环地址。通过 SSH 隧道访问：

```bash
ssh -L 3000:127.0.0.1:3000 \
    -L 9090:127.0.0.1:9090 \
    user@server
```

浏览器打开：

- Grafana：`http://127.0.0.1:3000`
- Prometheus：`http://127.0.0.1:9090`

Grafana 已自动配置 Prometheus 数据源和“囍事帮运行概览”仪表盘。

建议告警：

- `up{job="wedding-app"} == 0`
- HTTP 5xx 比例持续升高
- JVM Heap 持续超过 80%
- Redis 不可用
- 磁盘使用率超过 80%
- 备份任务超过 26 小时未成功

## 备份与恢复

Windows 执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\backup-mysql.ps1
```

恢复演练：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\restore-mysql.ps1 `
  -BackupFile .\backups\wedding-YYYYMMDD-HHmmss.sql.zip `
  -TargetDatabase wedding_restore_verify `
  -CreateDatabase `
  -ConfirmRestore
```

当前真实演练结果：

```text
恢复表数量：9
Flyway 版本：18
临时恢复库已删除
```

生产建议：

- 每日 02:00 自动备份
- 备份上传到阿里云 OSS
- OSS 开启版本控制和生命周期
- 至少保留 30 天
- 每月做一次恢复到临时库的演练

## 用户反馈闭环

- 所有登录成员可在侧边栏打开“意见反馈”
- 反馈记录评分、页面、角色和时间
- 管理员可在 `/dashboard/feedback` 查看
- 建议每周按评分和页面聚合，优先修复高频问题

## Git 发布

建议流程：

```bash
git push -u origin refactor/vue-spa
```

在 GitHub 创建 PR，等待 CI：

1. Backend tests
2. MySQL migration
3. Frontend unit/coverage/build
4. Playwright E2E

CI 全绿后合并 `main`，再打标签：

```bash
git tag -a v1.0.0 -m "first production release"
git push origin v1.0.0
```

## 外部阻塞项

以下操作必须有真实外部账号，仓库不能代为完成：

- 域名备案和 DNS 解析
- 阿里云安全组与 ECS
- 短信供应商签名、模板和 Token
- DeepSeek 正式 Key
- GitHub PR 和云端 CI 结果
