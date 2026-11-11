# 阿里云 ECS 部署

## 1. 准备服务器

建议配置：

- Ubuntu 22.04 LTS 或 Alibaba Cloud Linux 3
- 2 核 CPU、4 GB 内存
- 已安装 Docker Engine 和 Docker Compose Plugin
- 安全组只开放 `22`、`80`、`443`；调试阶段可临时开放 `8080`

先更新服务器并确认 Docker：

```bash
sudo systemctl enable --now docker
docker --version
docker compose version
```

如果拉取基础镜像较慢，可在 ECS 上配置阿里云容器镜像服务的 Docker 加速器。加速器属于服务器环境配置，不需要修改项目的 Dockerfile。

## 2. 上传项目

推荐从 Git 仓库拉取：

```bash
git clone <your-repository-url> wedding-helper
cd wedding-helper
cp .env.example .env
```

也可以在本机执行：

```bash
scp -r wedding-helper root@<ecs-public-ip>:/opt/
```

源码公开时不要上传本机 `.env`、`.git` 中的私密提交记录或数据库备份。

## 3. 填写生产环境变量

```bash
nano .env
```

必须填写：

- 两组不同的 MySQL 强密码
- 至少 8 位的预置账号初始密码
- 至少 64 个随机字符的 `JWT_SECRET`
- DeepSeek API Key
- 真实域名对应的 `CORS_ALLOWED_ORIGINS`

生成随机 JWT 密钥：

```bash
openssl rand -base64 48
```

如果需要开放短信注册和验证码登录，将 `SMS_PROVIDER` 改为 `http`，填写真实短信网关地址和 Token，并保持 `SMS_DEV_MODE=false`。

## 4. 构建并启动

```bash
docker compose config
docker compose up -d --build
docker compose ps
docker compose logs -f app
```

本机验证：

```bash
curl http://127.0.0.1:8080/api/health
```

## 5. 配置 Nginx 和 HTTPS

应用端口只应通过 Nginx 暴露。示例配置：

```nginx
server {
    listen 80;
    server_name wedding.example.com;

    client_max_body_size 10m;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        proxy_buffering off;
        proxy_cache off;
        proxy_read_timeout 300s;
    }
}
```

`proxy_buffering off` 用于保证 SSE 打字机效果不被 Nginx 缓冲。

申请证书后，将 HTTP 跳转到 HTTPS。建议使用 Certbot 或阿里云数字证书。

## 6. 更新版本

```bash
git pull
docker compose up -d --build --remove-orphans
```

不要执行 `docker compose down -v`，该命令会删除 MySQL 数据卷。

## 7. 数据备份

```bash
docker compose exec -T db sh -c \
  'mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' \
  > "wedding-$(date +%F-%H%M).sql"
```

建议将备份同步到阿里云 OSS，并设置定期备份任务。

## 8. 上线前检查

- 已替换全部演示密码和密钥
- MySQL 端口未映射到公网
- `SMS_DEV_MODE=false`
- `CORS_ALLOWED_ORIGINS` 只包含正式域名
- Nginx 已关闭 SSE 缓冲
- 已启用 HTTPS
- 已确认数据库备份和容器自动重启策略
