# 测试策略

## 测试金字塔

| 层级 | 工具 | 重点 |
| --- | --- | --- |
| 后端单元 | JUnit 5 + Mockito | 业务规则、乐观状态、权限异常、AI Tool 内部校验 |
| 后端接口 | MockMvc + Spring Security | 401/403、统一响应、JWT、分页和参数校验 |
| 数据迁移 | Flyway + 真实 MySQL 8 | V1–V19、Refresh Token 状态表、索引、外键、种子数据 |
| 前端单元 | Vitest + jsdom | API、SSE、Store、滚动、语音输入、CSV、组件事件 |
| 浏览器 E2E | Playwright | 公开路由、登录、刷新守卫、角色权限 |
| 真实 Smoke | Headless Edge + 临时账号 | 真后端、真 Cookie、真 SSE、Canvas、长辈模式 |

## 后端

```powershell
./mvnw test
```

默认测试使用 H2，MySQL 迁移测试按环境变量跳过。

当前结果：64 项测试，63 通过，1 项 MySQL 集成测试默认跳过。

```powershell
powershell -ExecutionPolicy Bypass -File .\verify-mysql-migrations.ps1
```

该脚本创建一次性 MySQL 8 容器，验证完成后删除，不触碰业务数据卷。

## 前端单元测试

```powershell
cd frontend
npm test
npm run test:coverage
```

当前结果：

- 14 个测试文件。
- 23 个测试通过。
- API / Store / Composable / Utils 行覆盖率 68.57%。

测试重点：

- API Envelope 解包。
- 401 后只刷新并重试一次。
- SSE 分块解析和单帧批量更新。
- 显式 `Accept: text/event-stream`。
- Access Token 不进入 localStorage。
- 并发 Refresh 共享同一 Promise。
- Refresh Token 单次使用、轮换和重放吊销。
- 任务乐观完成失败回滚。
- 礼金局部汇总、游戏加载、长辈模式持久化。
- 上翻历史时不自动吸底。
- 语音输入结果和失败回退。
- CSV 逗号、引号和 BOM 转义。
- 家庭动态加载。
- 反馈 API 请求契约。

## Playwright E2E

```powershell
cd frontend
npm run test:e2e
```

当前 20 个用例：

1. 欢迎页 Router 跳转不整页刷新。
2. 未登录访问工作台返回身份页。
3. 新郎登录并进入任务页。
4. 父亲进入礼金账本。
5. 非父母角色访问礼金被送回任务页。
6. 家庭动态加载脱敏事件。
7. 普通成员提交产品反馈。
8. 管理员查看用户反馈。
9. 新郎侧栏使用银蓝主题。
10. 新娘侧栏使用粉白玫瑰主题。
11. 手机侧栏默认隐藏、滑出并在选菜单后收起。
12. 不刷新页面切换账号时清空上一账号工作区。
13. 切换主题时页面内容和 AI 助手颜色同步变化。
14. 管理员进入反馈页时只有一个菜单项高亮。
15. 成员切换并持久化视觉主题。
16. 手机端关闭侧边栏后，反馈弹窗仍可输入和提交。
17. SSE 一次性返回整段文字时，助手仍按节奏逐字显示。
18. 桌面欢迎页客服悬浮球保持在手机预览框内。
19. 手机身份页显示清晰的下滑提示，登录 Tab 满足触控高度。
20. 手机首页内容不被底部导航遮挡，问候语不重复。

E2E 通过路由拦截模拟 API，不依赖真实数据库、短信或 AI 服务。

## 真实环境 Smoke

真实 Smoke 使用临时账号和 Refresh Cookie，环境变量不写入仓库。覆盖：

- 登录恢复和页面刷新。
- 任务创建与乐观完成。
- 游戏库和详情弹窗。
- 礼金二次确认和入账。
- Canvas 启动与长辈模式降级。
- 悬浮 AI 助手和真实 DeepSeek 流式回复。

## CI

GitHub Actions 分开执行：

- Backend tests。
- MySQL migration。
- Frontend typecheck、coverage、build。
- Playwright Chromium E2E。
- Redis 原子限流脚本与 MySQL 备份恢复独立验证。

任何一层失败都会阻止合并。
