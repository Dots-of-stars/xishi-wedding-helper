# 阿里云 ECS 生产部署

推荐使用项目内置的 Caddy 自动 HTTPS、Redis 和监控栈。

完整 Runbook 见 [docs/PRODUCTION_READINESS.md](docs/PRODUCTION_READINESS.md)。

## 概要

1. 域名解析到 ECS。
2. 安全组开放 `22`、`80`、`443`。
3. 克隆仓库并创建生产环境变量。
4. 使用基础 Compose + 生产 Compose + 监控 Compose 启动。

```bash
git clone https://github.com/Dots-of-stars/xishi-wedding-helper.git
cd xishi-wedding-helper
cp .env.production.example .env
nano .env

docker compose \
  -f docker-compose.yml \
  -f docker-compose.prod.yml \
  -f docker-compose.observability.yml \
  up -d --build
```

访问 `https://你的域名`。

## 端口

- Caddy：公网 `80/443`
- Nginx、Spring Boot、Prometheus、Grafana：仅宿主机 `127.0.0.1`
- MySQL、Redis：仅 Docker 内部网络

## 不要执行

```bash
docker compose down -v
```

该命令会删除数据库和 Redis 数据卷。
