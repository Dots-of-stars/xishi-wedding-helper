# 囍事帮 · 视觉体验改进与优化方案（Vue 3 主工程）

> 适用工程：`D:/developed/wedding-helper`（Vue 3 + TS + Pinia + vue-router + Vite）
> 生成日期：2026-12-02
> 依据：真实浏览器审计（Microsoft Edge / Playwright），而非静态代码猜测
> 配套文档：`docs/EXPERIENCE.md`（已有的 SSE、滚动、Canvas、长辈模式策略，本方案不重复，且**不破坏**其中约定）
>
> **落地进度：1.1 / 1.2 / 1.3 已完成（2026-12-02 17:45），P1、P2 待做。详见文末「落地记录」。**

---

## 0. 先说清楚两件事

**① 旧文档作废。** 上一轮生成的 `D:/developed/Desktop/wedding-helper/UI-OPTIMIZATION.md` 是针对另一个原生 JS SPA 工程的（4 套主题、`?raw` 视图、hash 路由），**不适用于本工程**。本文件是唯一有效的改进清单。

**② 审计方法与结论。** 430×900 手机、375×667 小屏、1280×900 桌面；`groom` / `father` 两个真实账号登录；三套主题（暖粉 / 蓝调 / 中式）；覆盖欢迎页、身份页、登录弹窗、工作台首页 / 清单 / 动态 / 礼金簿。最终一次全量审计 **零控制台错误、零 pageerror**。

**整体判断：底座是健康的。** Vue 组件化的 scoped 样式、角色驱动的默认主题（`GROOM→blue`、`BRIDE→blush`、其他→`festive`）、长辈模式（`docs/EXPERIENCE.md`）、统一 SSE、任务 / 礼金 / 动态的信息密度都做对了。**问题集中在三个面：开发环境可用性、对比度与字号下限、跨断点构图**。本方案只调配置、令牌值、间距与定位规则，**不动路由结构、不动组件拆分、不动后端接口**。

审计产物：`.verify/vue/*.png`（截图）、`.verify/vue/vue-audit-full.json`（逐屏结构化数据），位于 WorkBuddy 工作区 `C:/Users/abc/WorkBuddy/2026-12-02-12-55-08/.verify/`。

---

## P0 · 必须先修

### 1.1 开发环境登录必 403（功能性 P0，不是视觉问题，但会挡住一切体验验证）

**现象**：浏览器从 `http://localhost:5173` 调 `/api/auth/login` → `403 Forbidden`；`curl` 不带 `Origin` 头 → `200`。

**实测证据**

```bash
# 直连后端，不同 Origin
curl -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -H 'Origin: http://localhost:5173' -d '{"username":"groom","password":"88888888"}'   # 403
curl -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -H 'Origin: https://your-domain.example' -d '{"username":"groom","password":"88888888"}'  # 200
curl -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"groom","password":"88888888"}'                                     # 200（无 Origin）
```

**根因链（四份文件都查过了）**

| 位置 | 内容 |
|---|---|
| `.env:22` | `CORS_ALLOWED_ORIGINS=https://your-domain.example`（**部署占位符未替换**） |
| `docker-compose.yml:47` | 默认值其实是好的：`${CORS_ALLOWED_ORIGINS:-http://localhost:5173,http://localhost}`，但被 `.env` 覆盖 |
| `start-project.ps1:159,230` | 脚本会正确注入 `localhost:$Port / 127.0.0.1:$Port / localhost:5173 / 127.0.0.1:5173`，**但当前容器不是用这个脚本起的** |
| `SecurityConfig.java:42,101-107` | `@Value("${app.cors.allowed-origins:...}")` 逗号切分后 `setAllowedOrigins`；运行中容器实测 `SPRING_PROFILES_ACTIVE=prod`、白名单只有占位符 |

当前运行实例：`wedding-helper-app-1`（docker compose，已运行 3 小时）、`wedding-helper-web-1`（nginx:80）、`wedding-helper-db-1`。**Vite dev 代理会原样转发浏览器带上的 `Origin`，于是开发态全挂**；走 nginx:80 的正式入口因为不带该 `Origin` 能通，所以平时感觉不到。

**额外风险（值得写进面试复盘）**：`frontend/playwright.config.ts:15,21` 的 e2e 跑在 `127.0.0.1:4174`，但 `e2e/api-mocks.ts` 把所有 `/api/*` 都 mock 掉了——**测试全绿并不能证明真机可用**。这正是「自测覆盖 ≠ 真实链路」的典型例子。

**改法（二选一，推荐 A）**

- A：删掉或注释 `.env:22`，让 compose 默认值生效；**或**改成
  `CORS_ALLOWED_ORIGINS=http://localhost:5173,http://127.0.0.1:5173,http://localhost,https://your-domain.example`
- B：统一用 `start-project.ps1` 启动，避免 `.env` 与脚本两套来源打架
- 改完必须重建容器：`docker compose up -d --force-recreate app`（只改文件不重建，运行中的 env 不变）

**验收**：带 `Origin: http://localhost:5173` 的登录 POST 返回 200；浏览器从 5173 登录能进 `/dashboard/home`；`npm run dev` 起的开发态可用。

---

### 1.2 Hero 白字对比度不达标（全站最影响观感的一条）

欢迎页 Hero 渐变 `linear-gradient(135deg,#de7ca8,#9e86cf 58%,#7a9bdc)`（`WelcomeView.vue:374-376`），白字实测：

| 元素 | 当前 | 实测对比度 | 门槛 |
|---|---|---|---|
| 大标题白字 on 粉端 `#DE7CA8` | `#fff` | **2.78:1** | 大号粗体 ≥3:1 |
| 大标题白字 on 中段 `#9E86CF` | `#fff` | 3.10:1 | 勉强过 |
| 大标题白字 on 蓝端 `#7A9BDC` | `#fff` | **2.78:1** | ✗ |
| `.welcome-eyebrow` 9px / opacity .7 | 半透白 | **2.10–2.31:1** | 正文 ≥4.5:1 |
| `.welcome-subtitle` 12px / rgba(255,255,255,.75) | 半透白 | **2.19–2.43:1** | ✗ |

工作台三套 Hero（`DashboardView.vue:409-482`）里，**暖粉**同样偏弱：白字 2.78:1（起点）/ 4.23:1（终点），muted 半透白仅 2.21:1；蓝调 4.18/10.05、中式 8.60/12.52 达标。

**改法（数值都算过）**：在 Hero 文字区叠一层深紫压暗罩 `#3C1E46`：

- `alpha 0.20` → 粉端白字 **3.72:1**（大标题过线）
- `alpha 0.35` → **4.73:1**（正文过线）
- `alpha 0.40` → **5.14:1**

推荐：Hero 加 `linear-gradient(180deg, rgba(60,30,70,.22), rgba(60,30,70,.38))` 叠层（上浅下深，文字主要在下半区），同时把 eyebrow / subtitle 的 `opacity:.7` / `rgba(...,.75)` 改成**不透明白 + 局部深色胶囊底**，不要靠半透明白压在渐变上。暖粉 Hero 同样加罩。

**验收**：用浏览器取 `getComputedStyle` 计算白字与背景混合色，粉/蓝两端都 ≥3:1（大标题）、正文 ≥4.5:1。

---

### 1.3 字号下限 8px → 12px

`WelcomeView.vue` 里硬编码的 `font-size` 有：`8px`(:496)、`9px`(:361,:413,:514,:533,:570,:676,:731,:769)、`10px`(:447,:612)、`11px`(:491,:527,:706)。工作台各屏还有 `small@10px`。8–9px 在 430 宽手机上已经接近不可读，且和 `--app-muted` 低对比叠加。

**改法**：建立 `--fs-xs:12px` / `--fs-sm:13px` 令牌（可放 `styles/vue-app.css` 或 `DashboardView.vue` 的 `.vue-dashboard` 块），把 `<12px` 全部替换；英文眉标（`WEDDING DAY · 2027`、`TODAY`、`GIFT RECORDS`）允许保留装饰性，但**至少 11px 且对比度 ≥4.5:1**（长辈模式已隐藏这些 kicker，`vue-app.css:29-46`，别改坏这个逻辑）。

---

## P1 · 构图与跨断点

### 2.1 桌面端「问我」FAB 掉出手机框（1280×900 实测）

`WelcomeView.vue:574-581`：`.welcome-ai-fab` 是 `position:fixed; bottom:25px; right:max(20px, calc((100vw - 460px)/2 + 18px))`。桌面上欢迎页是一张约 460px 宽、内容高度的居中卡片，**卡片底边远高于视口底部**，于是 FAB 水平方向贴着卡片、垂直方向却悬在卡片下方的空白里，像「漏出来的按钮」。

**改法**：给欢迎页外层容器加 `position:relative`，FAB 改 `position:absolute; right:18px; bottom:25px`（相对卡片定位）；手机上外层容器高度是 `100dvh`，视觉位置不变。不要用 `fixed` + `100vh` 计算。

### 2.2 375×667 小屏内容被底部 Dock 压住

实测 `document.scrollHeight = 923`，视口 667，**256px 在折叠线下**；375 首页截图里「今日待办」白卡被固定 Tab 栏 + 中央 FAB 切掉一半。页面能滚，但没有 `padding-bottom` 给固定 Dock 让位，滚到底最后一块内容仍会被遮。

**改法**：滚动容器加 `padding-bottom: calc(var(--dock-h) + 24px)`（Dock 实测约 72–80px，FAB 向上凸出约 28px，合计留 ≥110px）；给 `env(safe-area-inset-bottom)` 留量。验收：375×667 滚到底时，最后一张卡完整可见、不被 Tab 栏覆盖。

### 2.3 身份页底部截断、无滚动提示

`/select-role` 在 430×900 下 `docH=1170`（270px 在折叠线下），「管理员」卡片只露一半，没有任何滚动引导。

**改法**：卡片间距/高度压缩到总高 ≤900，或底部加半透明渐隐 + 「下滑查看更多」提示；不要让用户以为只有 4 个身份。

### 2.4 工作台首页重复问候

顶部小字「下午好，新郎 / 今日筹备」+ 主标题「下午好，新郎 / 愿所有期盼，如期而至」，同一句话出现两次，右上角还有一个孤立的「新」圆钮。

**改法**：顶部只保留页面标题（`今日筹备`）或只保留问候，二选一；「新」圆钮改名或移除（当前无文案、无 `aria-label`，读屏器也读不懂）。

---

## P2 · 一致性、数据、可维护性

### 3.1 三套样式系统并存（架构层，建议排期而不是顺手改）

- `src/style.css`：**4175 行、84KB**，遗留自旧版（Ma Shan Zheng、`#e5b958` 金、`新春红` 语义）。`main.ts:7` 全局引入。实测 254 个类选择器中 **183 个（72%）在 `.vue/.ts/.js` 里没有任何引用**。
- `views/WelcomeView.vue` / `DashboardView.vue` 的 `<style scoped>`：各自带一套调色板与排版。
- `LoginView.vue` 的身份/登录弹窗仍在用 `style.css` 的 `role-btn` / `login-dialog` / `login-card`——**这解释了为什么欢迎页很精致、登录弹窗却像另一代产品**。
- `styles/vue-app.css`（70 行）：只放长辈模式等少量全局规则。

**改法（分两步，别一次重构）**：① 先把登录/身份视图迁到 scoped 样式，让 `style.css` 不再承担活跃 UI；② 再把剩余未引用的 183 个类按块删除或拆成 `legacy-*.css` 按需加载。收益：CSS 体积下降、三处字号/圆角/阴影不再漂移。

### 3.2 主题令牌是 scoped + 硬编码

`DashboardView.vue:409-482` 的三套主题用 `.vue-dashboard[data-theme=...]` 定义 `--app-*` 变量，值全是硬编码 hex，且只在 Dashboard 作用域内；欢迎页 / 身份页用另一套渐变。三主题各自 `--app-muted` 实测：

| 主题 | `--app-muted` | on 白卡 | on 背景 |
|---|---|---|---|
| 暖粉 `#876F77` | 4.59:1 | 4.25:1（背景未过线） |
| 蓝调 `#6F829B` | **3.93:1** | **3.55:1** |
| 中式 `#8B6F5F` | 4.45:1 | 4.08:1 |

**建议替换（都算过，全部 ≥5.17:1）**：暖粉 `#6B5560`、蓝调 `#526884`、中式 `#725547`。长期建议把 `--app-*` 提升为 `:root` 级令牌，欢迎页/身份页复用同一组，避免「三套主题只覆盖工作台」的半套设计系统。

### 3.3 可见触控目标（比旧工程好很多，只需补几处）

按**真实可见**（排除隐藏侧边栏）重测：欢迎页 0/2 不达标、动态页 0/7；需补的只有：

| 位置 | 实测 | 建议 |
|---|---|---|
| 登录弹窗关闭 `×` | 34×34 | `::before` 命中垫撑到 44×44 |
| 登录/注册/手机号 3 个 Tab | 113×35 | `min-height:44px`（视觉高度可不变） |
| 首页「查看全部」 | 44×15 | 加 `padding:12px 4px` |
| 首页「去安排一件事」 | 72×16 | 同上 |
| 清单筛选 chip ×4 | h=40 | `min-height:44px` |
| 身份页 brand 链接 | 153×34 | 低优先级，可不动 |

**参考现成实现**：`styles/vue-app.css:37-41` 长辈模式已强制 `button/input min-height:48px; font-size:16px`——普通模式直接复用这个尺度即可，不必另发明。

### 3.4 演示数据里有乱码（第一印象问题）

`GET /api/tasks` 真实返回 `{"title":"Day3??????"}`，清单页直接渲染成 `Day3??????` + 「负责人·新郎」浅灰小字。**这不是前端编码 bug**：`docker-compose.yml:12-13` 已配 `utf8mb4`，`DB_URL` 也带 `characterEncoding=UTF-8&useUnicode=true`；是数据库里那行种子数据本身就是问号。

**改法**：清掉或改写该行演示数据（例如「确认婚宴菜单」），并给种子数据加一条校验；否则作品演示时第一张卡片就是乱码。

### 3.5 零碎一致性

- 礼金簿记录里 `据 · 12/02 16:28` 前缀语义不明（疑为截断），改成「登记于 12/02 16:28」。
- 中式主题只有标题用楷体（`--app-display-font`），正文仍无衬线 → 半套排版；要么正文也换，要么统一。
- 英文眉标（`WEDDING DAY`、`WELCOME BACK`、`THE COUPLE / ELDERS / COMPANIONS`、`TODAY`、`GIFT RECORDS`）是**系统性装饰语言**，建议保留，但按 1.3 提高字号与对比度；长辈模式已隐藏它们，别重复处理。
- 欢迎页 hero 内 `137 天后见` 与下方独立卡片 `距离婚礼还有 137 天` 数值重复，二选一或让下方卡片承担别的信息（如筹备进度）。

---

## 明确不要动的东西（改的时候最容易弄丢）

1. `useSseStream` 的重试 / 心跳 / rAF 合帧、`useSmartScroll` 的 72px 阈值、`FestiveCanvas` 的帧率降级与 `prefers-reduced-motion`——见 `docs/EXPERIENCE.md`。
2. 长辈模式：根字号 18px、控件 48px、隐藏英文 kicker、关闭 Canvas。它是全站最接近无障碍达标的状态，可作为普通模式改造的参照。
3. 角色驱动的默认主题（`GROOM→blue`、`BRIDE→blush`、长辈模式→`festive`）与 `wedding.visualTheme` 持久化。
4. 后端接口、JWT、角色权限（仅父母可登记礼金）、数据库结构——本轮**零后端代码改动**。
5. 路由结构、组件拆分、任务/礼金/动态的信息密度（工作台四屏完成度最高，别为了「留白」把它掏空）。
6. e2e 的 mock 策略：修完 1.1 后可以补一条「真后端登录」的冒烟用例，但不要删掉现有 mock 用例。

---

## 落地顺序（给赶时间的版本）

1. **先做 1.1**（5 分钟）：改 `.env` + 重建容器，开发态恢复可用，否则后续所有验证都做不了。
2. **再做 1.2 + 1.3**（约 45 分钟）：Hero 压暗罩 + 字号收口，全站可读性立刻及格，性价比最高。
3. **然后 2.1 / 2.2 / 2.4**（约 1 小时）：三个纯 CSS/定位问题，截图对比最直观。
4. **3.4 演示数据**（2 分钟）：作品演示前必做。
5. **3.1 样式系统整合**单独排期，别和前面混在一起改。

---

## 验收清单

- [ ] `curl -H 'Origin: http://localhost:5173' … /api/auth/login` → 200
- [ ] 浏览器 `http://localhost:5173` 真实登录 `groom/88888888` 进入 `/dashboard/home`
- [ ] 欢迎页 Hero 白字在粉/蓝两端 ≥3:1（大标题）、eyebrow/subtitle ≥4.5:1
- [ ] 全站无 `<12px` 正文；英文眉标 ≥11px 且对比度达标
- [ ] 1280×900 下 FAB 位于手机框内部，不掉到底部空白
- [ ] 375×667 滚到底，最后一张卡不被 Dock/FAB 遮挡
- [ ] `/select-role` 430×900 全部身份可见或有明确滚动提示
- [ ] 首页问候只出现一次；「新」圆钮有明确文案/`aria-label`
- [ ] 登录弹窗关闭、3 个 Tab、筛选 chip、两个文字链接命中区 ≥44×44
- [ ] 三主题 `--app-muted` 在白卡与背景上均 ≥4.5:1
- [ ] 清单页不再出现 `Day3??????`
- [ ] 长辈模式、SSE、Canvas、`prefers-reduced-motion` 回归通过
- [ ] `npm run build` + `npx playwright test` 通过，浏览器控制台零 `pageerror`

**复测方式**：审计脚本 `.verify/vue-audit-full.mjs`（需 `localhost:5173` dev + `localhost:8080` 后端；脚本内用 Node 侧无 Origin 隧道绕开 CORS，仅用于审计，正式修复仍按 1.1），配套 `.verify/vue-targets.mjs` 检查可见触控目标、`smallCount` 收敛即为达标。

---

## 落地记录（2026-12-02 17:45）

### ✅ 1.1 CORS 修复

- `.env:22` 改为 `CORS_ALLOWED_ORIGINS=https://your-domain.example,http://localhost:5173,http://127.0.0.1:5173,http://localhost,http://127.0.0.1`，并加了说明注释。
- `docker compose up -d --force-recreate app` 重建容器；`docker inspect` 确认新白名单已生效。
- 验收：`Origin` 为 `localhost:5173` / `127.0.0.1:5173` / `localhost` / 占位域名的登录 POST **全部 200**；真浏览器从 `localhost:5173` 登录 `groom/88888888` 直接进入 `/dashboard/home`，**0 个 API 失败**（`.verify/vue-login-check.mjs`）。

### ✅ 1.2 Hero 对比度

- `WelcomeView.vue` / `LoginView.vue` 两处同族渐变 Hero 新增压暗罩 `linear-gradient(180deg, rgba(60,30,70,.32), rgba(60,30,70,.42))`；文字区实测白字 **4.9–5.3:1**（原 2.78:1），eyebrow / subtitle / couple pill 改为不透明白或 `.92` 白。
- `DashboardView.vue` 暖粉 Hero 加 `.34` 深紫罩、`--app-hero-muted` 改不透明白 `#FFF9FB`；蓝调 Hero 加 `#16233D` @ `.18` 罩、`--app-hero-muted` 改 `#ECF6FF`（小字 13px 实测 ≥4.6:1）。中式已达标，未动。
- 浅底灰字一并加深：`#6E5A73` / `#6E5E72` / `#6A5A6E`（白卡 6.23:1、浅底 5.26–5.92:1）。
- 运行时校验：`.verify/vue-blush-check.mjs` 确认暖粉主题下 `heroBg` 含罩层、`heroTextColor = rgb(255,249,251)`、muted `13px` 不透明白。

### ✅ 1.3 字号下限

- `WelcomeView.vue` 16 处、`LoginView.vue` 10 处、以及 `HomeDashboard / TaskCard / TaskPage / GiftLedger / GameCenter / FamilyTimeline / FeedbackReview / FeedbackWidget / DashboardView` 中共 26 处 `<12px` 全部提升到 12px；装饰性英文眉标保留 11px（符合文档规则）且颜色加深到 6.23:1。
- 全站 computed 字号扫描（`.verify/vue-font-scan.mjs`）：welcome 0 处、dashboard 0 处、roles/login-dialog 仅 5 个 11px 英文眉标。

### 回归验证

| 项目 | 结果 |
|---|---|
| `npm run build` | ✓ 2.75s，全部 chunk 正常 |
| `npm run typecheck` | ✓ 无错误 |
| `npm test`（vitest） | ✓ 13 文件 / 20 测试全通过 |
| `npm run test:e2e`（Playwright） | ✓ 15 用例全通过 |
| 全量视觉审计 | ✓ 零 console error / pageerror；`tinyFonts` 清空；`small` 由 8px/3.4:1 → 12px/6.23:1 |

> 审计里 `badContrast: p=1` 是脚本把玻璃卡 `rgba(255,255,255,.76)` 误当作 Hero 背景的**假阳性**——Hero 真实背景是渐变+罩层（脚本无法解析 `background-image`），实际对比度按混合色计算 ≥4.9:1。

### 改动文件清单

`.env`（CORS）、`frontend/src/views/WelcomeView.vue`、`frontend/src/views/LoginView.vue`、`frontend/src/views/DashboardView.vue`、`frontend/src/components/dashboard/HomeDashboard.vue`、`frontend/src/components/tasks/TaskCard.vue`、`frontend/src/components/tasks/TaskPage.vue`、`frontend/src/components/gifts/GiftLedger.vue`、`frontend/src/components/games/GameCenter.vue`、`frontend/src/components/activity/FamilyTimeline.vue`、`frontend/src/components/feedback/FeedbackReview.vue`、`frontend/src/components/feedback/FeedbackWidget.vue`、`docs/UI-OPTIMIZATION.md`（本文档）。

**Java 后端代码零改动。** 后续按 2.1 → 2.2 → 2.4 → 3.4 继续。

---

## 验收问题修复记录（2026-12-03）

- 管理员内部角色统一为 `HOST`，不再兼容不存在的 `ADMINISTRATOR` 权限值。
- 任务创建 DTO 删除客户端可传的 `ownerName`，负责人只从服务端安全上下文读取。
- 删除 `TaskRepository.findByStatus` 危险死方法。
- 未认证访问统一映射为 401 JSON，不再落入 500。
- CORS 只允许 `Authorization`、`Content-Type`、`Accept` 请求头。
- Prometheus 默认不暴露，监控 Compose 才显式开启；后端端口默认仅绑定宿主机回环。
- 生产环境启动时校验 JWT 密钥，拒绝默认值或不足 32 字符的弱密钥。
- 短信发送统一返回模糊提示，避免通过错误信息枚举手机号。
- Refresh Token 增加数据库状态、单次消费、轮换和重放吊销。
- 公开新人信息对非预置真实姓名做遮罩，降低匿名页面 PII 暴露。
