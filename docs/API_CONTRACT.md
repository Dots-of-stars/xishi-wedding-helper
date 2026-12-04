# API 契约

本文记录前端迁移 Vue 3 时应保持兼容的接口约定。所有 `/api/**` JSON 响应统一包在以下结构中：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

HTTP 状态码表达请求结果，`code` 与 HTTP 状态码保持一致。SSE 接口是唯一例外：成功的 `text/event-stream` 不套 JSON 信封。

## 认证

| 方法与路径 | 说明 |
| --- | --- |
| `POST /api/auth/login` | 账号密码登录，返回内存 Access Token 并通过 `Set-Cookie` 写入 HttpOnly Refresh Token |
| `POST /api/auth/refresh` | 单次消费 Refresh Cookie，轮换 Access / Refresh Token |
| `POST /api/auth/logout` | 清除 Refresh Cookie，并递增 `token_version` 使旧 Token 失效 |
| `GET /api/auth/session` | 返回当前成员身份、`memberId` 和 Access Token 到期时间 |

业务请求只使用 `Authorization: Bearer <access-token>`。前端不得根据 `localStorage.role` 判断权限。

Refresh Token 的 SHA-256 摘要保存在 `auth_refresh_token`。同一个已消费或已吊销 Token
再次出现时，服务端吊销整个会话族并递增成员 `token_version`，旧 Access Token 同时失效。

本地控制台短信只把验证码写入服务端日志。`SMS_EXPOSE_DEBUG_CODE` 默认关闭，避免把
cpolar 等公网隧道变成可读取验证码的接口。

## 任务

Legacy 列表请求继续返回数组：

```http
GET /api/tasks
GET /api/tasks?status=TODO
```

携带 `page` 或 `size` 时返回分页对象：

```http
GET /api/tasks?status=TODO&page=0&size=20
```

```json
{
  "content": [],
  "total": 0,
  "page": 0,
  "size": 20,
  "totalPages": 0,
  "hasNext": false
}
```

分页参数规则：

- `page` 从 0 开始，不能小于 0。
- `size` 默认 20，必须在 1 到 100 之间。
- 不传 `page` 和 `size` 时保持旧版数组响应，兼容现有前端。

| 方法与路径 | 说明 |
| --- | --- |
| `POST /api/tasks` | 为当前登录成员创建任务 |
| `GET /api/tasks/count` | 返回当前成员任务总数 |
| `PATCH /api/tasks/{id}/status` | 更新当前成员所拥有任务的状态 |
| `PUT /api/tasks/{id}` | 更新当前成员所拥有任务的标题和截止时间 |
| `DELETE /api/tasks/{id}` | 删除当前成员所拥有任务，成功返回 204 |

所有任务操作都从 `SecurityContext` 获取当前成员，不接受前端传入的负责人或成员 ID。

## 礼金

`GET /api/gifts` 仅允许 `FATHER`、`MOTHER` 调用：

```json
{
  "records": [],
  "total": 0,
  "count": 0
}
```

总额和数量由服务端计算。前端只负责格式化展示，不再作为金额统计的可信来源。

`POST /api/gifts` 仍返回新建的礼金记录。非父母角色返回 403。

## 游戏

`GET /api/games` 需要登录，按 ID 升序返回数据库中的婚礼游戏：

```json
[
  {
    "id": 1,
    "name": "猜歌名",
    "tags": "接亲,破冰,适老",
    "minPeople": 2,
    "maxPeople": 20,
    "durationMin": 15,
    "props": "手机或音箱、歌单",
    "rules": "播放歌曲前奏并抢答",
    "isSafe": true
  }
]
```

AI 主持词仍使用 `POST /api/ai/host-script` 的登录态 SSE 流。

## 家庭动态

`GET /api/activity?limit=20` 需要登录，按时间倒序返回家庭协作事件：

```json
[
  {
    "id": 1,
    "actorName": "新郎",
    "action": "TASK_COMPLETED",
    "summary": "完成了任务「买喜糖」",
    "createdAt": "2026-11-24T12:00:00"
  }
]
```

`limit` 范围为 1–50。礼金事件只记录发生过礼金登记，不会向动态接口暴露金额。

## 用户反馈

登录成员提交反馈：

```http
POST /api/feedback
```

```json
{
  "page": "/dashboard/tasks",
  "rating": 5,
  "message": "希望倒计时更醒目"
}
```

评分为 1–5，反馈内容最多 1000 字。管理员通过 `GET /api/feedback?limit=50` 查看，其他角色返回 403。

反馈写入按成员限流：默认每分钟 3 次、每天 20 次。

## 监控端点

以下端点不通过前端 Nginx 暴露，应用端口默认只绑定宿主机回环地址：

- `GET /actuator/health`
- `GET /actuator/info`

`GET /actuator/prometheus` 默认不暴露。启用监控 Compose 时才开放该端点和对应安全白名单。

## 错误

常见错误状态：

| 状态码 | 场景 |
| --- | --- |
| 400 | 参数为空、格式错误、任务状态非法、分页参数非法 |
| 401 | 未登录、Token 过期或 `token_version` 已失效 |
| 403 | 已登录但无权访问当前资源 |
| 404 | 当前成员所拥有的任务不存在 |
| 429 | 登录、短信或 AI 接口触发限流 |
| 500 | 未预料的服务端异常，不向前端暴露堆栈 |

SSE 开始前使用普通 HTTP 错误响应；流开始后 HTTP 状态已经固定为 200，流内错误通过 `event: error` 发送。
