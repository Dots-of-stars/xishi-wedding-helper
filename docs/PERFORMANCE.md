# 前端性能基线

本文件记录 Vue 3 重构前后的性能数据。Before 和 After 原始数据分别由 Headless Edge 自动采集：

- [frontend-baseline.json](baselines/frontend-baseline.json)
- [frontend-baseline-vue.json](baselines/frontend-baseline-vue.json)
- [frontend-baseline-vue-stage2.json](baselines/frontend-baseline-vue-stage2.json)
- [frontend-baseline-vue-stage3.json](baselines/frontend-baseline-vue-stage3.json)
- [frontend-baseline-vue-stage5.json](baselines/frontend-baseline-vue-stage5.json)

## 测量方法

执行：

```powershell
cd frontend
npm run baseline
```

测量环境：

- Vite 生产构建 + `vite preview`，访问地址为 `127.0.0.1:4173`。
- 每次先禁用浏览器缓存。
- 每个页面和设备组合采样 5 次，表中使用中位数。
- 桌面视口为 1440 × 900，正常 CPU。
- 手机视口为 390 × 844，DPR 2，CPU 降速 4 倍。
- Google Fonts 请求被屏蔽，保证公共页面基线可重复。
- 当前测量覆盖欢迎页和身份选择页；工作台需要登录 Cookie，后续在完整部署环境补充。

这些是本地实验室数据，适合做重构前后相对比较，不等同于公网 Lighthouse 分数或真实 4G 网络表现。

## Before：三 HTML 原生前端

| 页面 | 设备 | Load | FCP / LCP | CLS | 请求数 | 传输大小 | JS | CSS |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 欢迎页 | 桌面 | 85.6 ms | 140 ms | 0 | 7 | 18.9 KB | 3.8 KB | 12.8 KB |
| 身份选择 | 桌面 | 87.4 ms | 140 ms | 0 | 6 | 23.4 KB | 5.3 KB | 12.8 KB |
| 欢迎页 | 手机 4× CPU | 352 ms | 356 ms | 0 | 7 | 18.9 KB | 3.8 KB | 12.8 KB |
| 身份选择 | 手机 4× CPU | 326.5 ms | 368 ms | 0 | 6 | 23.4 KB | 5.3 KB | 12.8 KB |

结论：本地静态资源体积不是当前最大问题，且 FCP/LCP 没有明显偏差。真正影响“丝滑感”的是多入口整页跳转、固定等待、重复 DOM 更新和持续动画。

## After：Vue 3 单入口

| 页面 | 设备 | Load | FCP / LCP | 请求数 | 传输大小 | JS | CSS |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 欢迎页 | 桌面 | 42.9 ms | 136 ms | 8 | 61.4 KB | 47.3 KB | 12.9 KB |
| 身份页 | 桌面 | 47.5 ms | 152 ms | 9 | 64.7 KB | 50.3 KB | 12.9 KB |
| 欢迎页 | 手机 4× CPU | 105.6 ms | 368 ms | 8 | 61.4 KB | 47.3 KB | 12.9 KB |
| 身份页 | 手机 4× CPU | 115.3 ms | 472 ms | 9 | 64.7 KB | 50.3 KB | 12.9 KB |

本阶段的关键收益不是把初始 JS 变小，而是完成结构迁移：

- Load 时间明显下降。
- 欢迎页到身份页不再整页刷新，也不再固定等待 620 ms。
- 身份恢复、401 刷新和路由权限有了统一入口。
- 身份页首次需要加载 Vue 运行时和路由代码，因此初始传输字节与手机 FCP 有所上升，这是框架化阶段的明确成本。

## 构建对比

| 指标 | Before | Vue 阶段 1 |
| --- | ---: | ---: |
| Vite 构建耗时 | 847 ms | 1,497 ms |
| `dist` 总体积 | 147,785 B | 210,730 B |
| `dist` gzip 后总体积 | 39,297 B | 71,987 B |
| `style.css` | 58,461 B | 58,914 B |
| 页面入口 | 3 个 HTML | 1 个 HTML |

Vue 运行时和 Router 带来约 32.7 KB gzip 的初始框架成本，但换来了单入口、统一路由和可维护的状态边界。

### 阶段 2：核心业务页组件化

| 指标 | 阶段 1 | 阶段 2 |
| --- | ---: | ---: |
| `dist` gzip 后总体积 | 71,987 B | 85,774 B |
| 欢迎页桌面 Load | 42.9 ms | 44.8 ms |
| 身份页桌面 Load | 47.5 ms | 50.8 ms |
| 欢迎页手机 Load | 105.6 ms | 112.5 ms |
| 身份页手机 Load | 115.3 ms | 108.1 ms |

阶段 2 增加的体积来自任务、礼金和游戏页面按路由懒加载的独立 chunk。公共页面并没有一次性加载全部业务代码；后续可以继续通过代码分割、共享 SSE composable 和 Canvas 降级控制增量。

### 阶段 3：流式、Canvas 与长辈模式

| 指标 | 阶段 2 | 阶段 3 |
| --- | ---: | ---: |
| `dist` gzip 后总体积 | 85,774 B | 93,242 B |
| 欢迎页桌面 Load | 44.8 ms | 48.7 ms |
| 身份页桌面 Load | 50.8 ms | 48.3 ms |
| 欢迎页手机 Load | 112.5 ms | 152.5 ms |
| 身份页手机 Load | 108.1 ms | 131.7 ms |

阶段 3 新增了悬浮助手、Canvas、统一 SSE composable 和动画降级逻辑。公共页面仍不加载工作台的 Canvas chunk；手机端 FCP 有波动，主要来自新增 lazily-loaded 交互代码和本地 Headless 环境调度噪声。真实业务体验的改进包括：

- AI token 按 `requestAnimationFrame` 批量提交，不再逐 token 修改 DOM。
- 用户上翻历史时停止自动吸底。
- Canvas 在长辈模式、减少动画偏好和页面隐藏时停止。
- Canvas 桌面最多约 68 个粒子，手机约 42 个，低于 100 个上限。
- 低帧率时自动减少粒子数量。

### 阶段 5：家庭协作与低门槛输入

| 指标 | 阶段 3 | 阶段 5 |
| --- | ---: | ---: |
| `dist` gzip 后总体积 | 93,242 B | 96,770 B |
| 欢迎页桌面 Load | 48.7 ms | 63.8 ms |
| 身份页桌面 Load | 48.3 ms | 45.6 ms |
| 欢迎页手机 Load | 152.5 ms | 155.2 ms |
| 身份页手机 Load | 131.7 ms | 118.2 ms |

新增家庭动态、快捷问题、语音输入和 CSV 导出后，gzip 体积增加约 3.5 KB。新增业务代码均按路由或交互懒加载，欢迎页变化主要来自快捷问题文案和 Headless 调度波动。

## 已知交互与渲染瓶颈

| 问题 | 当前实现 | 影响 |
| --- | --- | --- |
| 欢迎页固定等待 | 点击后 `setTimeout(..., 620)` 再整页跳转 | 每次进入身份页至少增加约 620 ms 的纯等待 |
| 多入口页面切换 | 欢迎页、身份页、工作台分别为独立 HTML | Router 无法做局部渲染，返回和前进会重新初始化 |
| AI 流式 DOM 抖动 | 每个 token 执行 `textContent +=` 后立即读取 `scrollHeight` | 读写交替触发强制同步布局 |
| 倒计时空转 | 常驻 1 秒定时器扫描所有 `[data-due-time]` | 没到截止时间变化时也在遍历 DOM |
| 任务全量重绘 | `replaceChildren()` 重建整张列表 | 完成一个任务后丢失节点身份，容易重复创建和闪烁 |
| Canvas 成本 | 桌面 88、手机 50 个粒子，带多次 `shadowBlur`，另有 2–4 只蝴蝶轨迹 | 手机 GPU/CPU 持续承担全屏动画成本 |
| 小字号密集 | `style.css` 中有 46 处 0.5–0.79rem 或小 px 字号 | 长辈可读性不足 |

## 下一阶段验收口径

Vue 3 重构后继续使用同一脚本测量欢迎页和身份页，并补充已登录工作台。需要对比：

- 欢迎页到身份页的用户感知切换时间，应从固定 620 ms 等待降到单页路由过渡。
- AI 回复应使用 rAF 批处理，同一帧最多提交一次文本更新。
- 工作台只用一个共享倒计时时钟，不再每秒扫描 DOM。
- 任务完成使用局部或乐观更新，不重建整张列表。
- Canvas 在低性能设备和长辈模式下可关闭或降级。
- 长辈模式关键字号不小于 18px，按钮点击热区不小于 44px。

## 当前测量限制

- 尚未接入 Lighthouse；当前使用 Navigation Timing、Paint、LCP、CLS、CDP 网络和 CPU 降速指标。
- 尚未自动登录测量工作台，因为本地数据库账号密码属于运行环境数据。
- 外部 Google Fonts 被主动屏蔽，公网首屏还可能受到字体网络波动影响。
- 音频播报、SSE 真实模型回复和 Canvas 长时间帧率需要后续增加专项场景。
