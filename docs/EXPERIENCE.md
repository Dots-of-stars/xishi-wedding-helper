# 体验与性能策略

## 统一 SSE

`src/composables/useSseStream.ts` 是欢迎页、游戏主持词和登录态 AI 助手的唯一流式入口。

- 使用 `fetch + ReadableStream`，因为 EventSource 无法携带 Authorization Header。
- 显式设置 `Accept: text/event-stream`。
- 解析 `token`、`error` 和注释心跳帧。
- 默认 45 秒空闲超时。
- 最多 3 次指数退避重试。
- 同一帧收到的 token 通过 `requestAnimationFrame` 合并，一次提交给 Vue。
- 组件卸载自动取消流和待提交帧。

## 智能滚动

`useSmartScroll` 只在用户距离底部 72px 内时自动跟随。用户上翻阅读历史时不会被新 token 抢回底部；界面显示“回到最新”按钮。

## Canvas 隔离

`FestiveCanvas.vue` 只在 GROOM、BRIDE 且未开启长辈模式时运行。

- 桌面目标约 68 个粒子，手机约 42 个，上限 90。
- 低核心数、低内存设备自动降低密度。
- 2 秒采样一次帧率，低于 42 FPS 时逐步减少粒子。
- `document.hidden` 时停止 rAF。
- 尊重 `prefers-reduced-motion`，只绘制静态帧。
- DPR 上限 1.5，减少高分辨率手机像素成本。

## 长辈模式

长辈模式保存在 `localStorage`，入口位于工作台标题栏。

- 根字号提升到 18px。
- 按钮、输入框最小高度 48px。
- 隐藏英文 kicker。
- 放大任务、游戏和礼金辅助文本。
- 停止 Canvas 动画，降低耗电和视觉干扰。

## 低门槛输入与导出

- 欢迎页和后台 AI 助手提供快捷问题，减少长辈输入成本。
- 任务标题支持 Web Speech API 中文语音输入；不支持时自动回退键盘。
- 礼金账本支持带 UTF-8 BOM 的 CSV 导出，姓名、备注中的逗号和引号会正确转义。

## 验证

浏览器 Smoke 覆盖：

- 新人 Canvas 启动。
- 长辈模式隐藏 Canvas。
- 退出长辈模式恢复 Canvas。
- 悬浮助手抽屉打开。
- 真实 AI 流式回复。
- 任务、礼金、游戏和无权限路由。
