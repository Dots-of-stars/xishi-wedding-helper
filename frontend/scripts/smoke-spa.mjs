import { spawn } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, statSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const baseUrl = process.env.SMOKE_BASE_URL || 'http://localhost:8080';
const refreshCookie = process.env.SMOKE_REFRESH_COOKIE;
const expectedRole = process.env.SMOKE_EXPECTED_ROLE || 'SIBLING';
const expectGifts = process.env.SMOKE_EXPECT_GIFTS === 'true';
const giftGuestName = process.env.SMOKE_GIFT_GUEST || '';
const expectCanvas = process.env.SMOKE_EXPECT_CANVAS === 'true';
const expectAiReply = process.env.SMOKE_EXPECT_AI === 'true';

if (!refreshCookie) {
    throw new Error('SMOKE_REFRESH_COOKIE is required');
}

function findBrowser() {
    const candidates = [
        process.env.BASELINE_BROWSER_PATH,
        'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
        'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
        'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
        'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe'
    ].filter(Boolean);
    for (const candidate of candidates) {
        try {
            if (statSync(candidate).isFile()) {
                return candidate;
            }
        } catch {
            // Try the next browser location.
        }
    }
    throw new Error('未找到 Edge/Chrome');
}

function wait(milliseconds) {
    return new Promise((resolve) => setTimeout(resolve, milliseconds));
}

async function waitForFile(path, timeoutMs = 15000) {
    const deadline = Date.now() + timeoutMs;
    while (Date.now() < deadline) {
        try {
            return readFileSync(path, 'utf8');
        } catch {
            await wait(100);
        }
    }
    throw new Error(`等待文件超时：${path}`);
}

async function waitForState(check, description, timeoutMs = 15000) {
    const deadline = Date.now() + timeoutMs;
    while (Date.now() < deadline) {
        const result = await check();
        if (result) {
            return result;
        }
        await wait(150);
    }
    throw new Error(`等待状态超时：${description}`);
}

class CdpClient {
    constructor(url) {
        this.nextId = 1;
        this.pending = new Map();
        this.listeners = new Map();
        this.socket = new WebSocket(url);
        this.opened = new Promise((resolve, reject) => {
            this.socket.addEventListener('open', resolve, { once: true });
            this.socket.addEventListener('error', reject, { once: true });
        });
        this.socket.addEventListener('message', (event) => {
            const message = JSON.parse(event.data);
            if (message.id) {
                const request = this.pending.get(message.id);
                if (!request) {
                    return;
                }
                this.pending.delete(message.id);
                if (message.error) {
                    request.reject(new Error(message.error.message));
                } else {
                    request.resolve(message.result);
                }
                return;
            }
            for (const listener of this.listeners.get(message.method) || []) {
                listener(message.params);
            }
        });
    }

    async send(method, params = {}) {
        await this.opened;
        const id = this.nextId++;
        const response = new Promise((resolve, reject) => {
            this.pending.set(id, { resolve, reject });
        });
        this.socket.send(JSON.stringify({ id, method, params }));
        let timer;
        const timeout = new Promise((resolve, reject) => {
            timer = setTimeout(() => {
                this.pending.delete(id);
                reject(new Error(`CDP 命令超时：${method}`));
            }, 15000);
        });
        try {
            return await Promise.race([response, timeout]);
        } finally {
            clearTimeout(timer);
        }
    }

    waitFor(method, timeoutMs = 15000) {
        return new Promise((resolve, reject) => {
            const listener = (params) => {
                clearTimeout(timer);
                this.listeners.get(method)?.delete(listener);
                resolve(params);
            };
            const timer = setTimeout(() => {
                this.listeners.get(method)?.delete(listener);
                reject(new Error(`等待浏览器事件超时：${method}`));
            }, timeoutMs);
            const listeners = this.listeners.get(method) || new Set();
            listeners.add(listener);
            this.listeners.set(method, listeners);
        });
    }

    close() {
        this.socket.close();
    }
}

async function evaluate(client, expression) {
    const result = await client.send('Runtime.evaluate', {
        expression,
        returnByValue: true,
        awaitPromise: true
    });
    return result.result.value;
}

async function navigate(client, url) {
    const loaded = client.waitFor('Page.loadEventFired');
    await client.send('Page.navigate', { url });
    await loaded;
    await wait(700);
}

async function reload(client) {
    const loaded = client.waitFor('Page.loadEventFired');
    await client.send('Page.reload', { ignoreCache: true });
    await loaded;
    await wait(900);
}

async function main() {
    const browserPath = findBrowser();
    const userDataDirectory = mkdtempSync(join(tmpdir(), 'wedding-smoke-'));
    const browser = spawn(
        browserPath,
        [
            '--headless=new',
            '--disable-background-networking',
            '--disable-breakpad',
            '--disable-crash-reporter',
            '--disable-extensions',
            '--disable-gpu',
            '--disable-software-rasterizer',
            '--no-default-browser-check',
            '--no-first-run',
            '--no-sandbox',
            '--remote-allow-origins=*',
            '--remote-debugging-address=127.0.0.1',
            '--remote-debugging-port=0',
            `--user-data-dir=${userDataDirectory}`,
            'about:blank'
        ],
        { stdio: 'ignore', windowsHide: true }
    );

    let client;
    let canvasFps = null;
    try {
        const activePort = await waitForFile(join(userDataDirectory, 'DevToolsActivePort'));
        const remotePort = Number(activePort.trim().split(/\r?\n/)[0]);
        const response = await fetch(
            `http://127.0.0.1:${remotePort}/json/new?${encodeURIComponent('about:blank')}`,
            { method: 'PUT' }
        );
        const target = await response.json();
        client = new CdpClient(target.webSocketDebuggerUrl);
        await Promise.all([
            client.send('Page.enable'),
            client.send('Runtime.enable'),
            client.send('Network.enable')
        ]);

        await navigate(client, `${baseUrl}/`);
        const welcomeText = await evaluate(
            client,
            `document.querySelector('#app')?.innerText || ''`
        );
        const compactWelcomeText = welcomeText.replace(/\s/g, '');
        if (!compactWelcomeText.includes('新春欢乐')) {
            throw new Error('欢迎页没有正常渲染');
        }

        await evaluate(client, `document.querySelector('.joy-gate')?.click()`);
        await waitForState(
            () => evaluate(
                client,
                `location.pathname === '/select-role' && document.body.innerText.includes('核心新人')`
            ),
            '欢迎页通过 Router 进入身份页'
        );
        const navigationEntries = await evaluate(
            client,
            `performance.getEntriesByType('navigation').length`
        );
        if (navigationEntries !== 1) {
            throw new Error('欢迎页到身份页发生了整页刷新');
        }

        await navigate(client, `${baseUrl}/dashboard`);
        await waitForState(
            () => evaluate(client, `location.pathname === '/select-role'`),
            '未登录访问工作台跳转到身份页'
        );

        const cookieResult = await client.send('Network.setCookie', {
            name: 'wedding_refresh',
            value: refreshCookie,
            url: baseUrl,
            path: '/api/auth',
            httpOnly: true,
            sameSite: 'Strict'
        });
        if (!cookieResult.success) {
            throw new Error('Refresh Cookie 注入失败');
        }

        await navigate(client, `${baseUrl}/dashboard`);
        await waitForState(
            () => evaluate(
                client,
                `location.pathname === '/dashboard/tasks' && document.body.innerText.includes('全部任务')`
            ),
            'Refresh Cookie 恢复登录并进入工作台'
        );

        const authenticatedState = await evaluate(
            client,
            `({
                path: location.pathname,
                role: localStorage.getItem('role'),
                hasLocalToken: Boolean(localStorage.getItem('authToken')),
                text: document.querySelector('#app')?.innerText || ''
            })`
        );
        if (authenticatedState.hasLocalToken) {
            throw new Error('Access Token 不应写入 localStorage');
        }
        if (authenticatedState.role !== expectedRole) {
            throw new Error(`角色恢复错误：${authenticatedState.role}`);
        }

        await reload(client);
        await waitForState(
            () => evaluate(
                client,
                `location.pathname === '/dashboard/tasks' && document.body.innerText.includes('全部任务')`
            ),
            '刷新页面后保持登录'
        );

        if (expectCanvas) {
            await waitForState(
                () => evaluate(
                    client,
                    `(() => {
                        const canvas = document.querySelector('canvas.festive-canvas');
                        return Boolean(canvas && !canvas.hidden);
                    })()`
                ),
                '新人角色 Canvas 背景启动'
            );
            canvasFps = await evaluate(
                client,
                `new Promise((resolve) => {
                    let frames = 0;
                    const startedAt = performance.now();
                    function sample(time) {
                        frames += 1;
                        if (time - startedAt >= 1500) {
                            resolve(frames * 1000 / (time - startedAt));
                            return;
                        }
                        requestAnimationFrame(sample);
                    }
                    requestAnimationFrame(sample);
                })`
            );
            await evaluate(
                client,
                `document.querySelector('.vue-elder-toggle')?.click()`
            );
            await waitForState(
                () => evaluate(
                    client,
                    `(() => {
                        const canvas = document.querySelector('canvas.festive-canvas');
                        return document.documentElement.classList.contains('elder-mode')
                            && Boolean(canvas && canvas.hidden);
                    })()`
                ),
                '长辈模式关闭 Canvas 动画'
            );
            await evaluate(
                client,
                `document.querySelector('.vue-elder-toggle')?.click()`
            );
            await waitForState(
                () => evaluate(
                    client,
                    `(() => {
                        const canvas = document.querySelector('canvas.festive-canvas');
                        return !document.documentElement.classList.contains('elder-mode')
                            && Boolean(canvas && !canvas.hidden);
                    })()`
                ),
                '退出长辈模式后恢复 Canvas'
            );
        }

        await evaluate(client, `document.querySelector('.assistant-fab')?.click()`);
        await waitForState(
            () => evaluate(client, `Boolean(document.querySelector('.assistant-drawer'))`),
            '悬浮 AI 助手抽屉打开'
        );
        if (expectAiReply) {
            await evaluate(
                client,
                `(() => {
                    const input = document.querySelector('.assistant-drawer input');
                    const valueSetter = Object.getOwnPropertyDescriptor(
                        HTMLInputElement.prototype,
                        'value'
                    ).set;
                    valueSetter.call(input, '你好，请用一句话祝新婚快乐');
                    input.dispatchEvent(new Event('input', { bubbles: true }));
                    document.querySelector('.assistant-drawer form').requestSubmit();
                })()`
            );
            await waitForState(
                () => evaluate(
                    client,
                    `(() => {
                        const replies = document.querySelectorAll(
                            '.assistant-messages article.assistant'
                        );
                        const text = replies[replies.length - 1]?.innerText || '';
                        return text.length > 12 && !text.includes('连接中断');
                    })()`
                ),
                'AI 助手返回流式内容',
                45000
            );
        }
        await evaluate(
            client,
            `document.querySelector('.assistant-drawer header button')?.click()`
        );

        await evaluate(
            client,
            `(() => {
                Array.from(document.querySelectorAll('button'))
                    .find((button) => button.textContent.includes('新增任务'))
                    ?.click();
            })()`
        );
        await waitForState(
            () => evaluate(client, `Boolean(document.querySelector('.create-task'))`),
            '打开新增任务表单'
        );
        await evaluate(
            client,
            `(() => {
                const input = document.querySelector('.create-task input[type="text"]');
                const valueSetter = Object.getOwnPropertyDescriptor(
                    HTMLInputElement.prototype,
                    'value'
                ).set;
                valueSetter.call(input, 'Vue 验收任务');
                input.dispatchEvent(new Event('input', { bubbles: true }));
                document.querySelector('.create-task').requestSubmit();
            })()`
        );
        await waitForState(
            () => evaluate(
                client,
                `document.body.innerText.includes('Vue 验收任务')`
            ),
            '任务创建后出现在卡片列表'
        );
        await evaluate(
            client,
            `(() => {
                const card = Array.from(document.querySelectorAll('.task-card'))
                    .find((item) => item.textContent.includes('Vue 验收任务'));
                card?.querySelector('.task-complete')?.click();
            })()`
        );
        await waitForState(
            () => evaluate(
                client,
                `(() => {
                    const card = Array.from(document.querySelectorAll('.task-card'))
                        .find((item) => item.textContent.includes('Vue 验收任务'));
                    return Boolean(card && card.textContent.includes('已完成'));
                })()`
            ),
            '任务乐观更新为已完成'
        );

        await navigate(client, `${baseUrl}/dashboard/activity`);
        await waitForState(
            () => evaluate(
                client,
                `location.pathname === '/dashboard/activity'
                    && document.body.innerText.includes('完成了任务「Vue 验收任务」')`
            ),
            '家庭动态显示任务完成事件'
        );

        await evaluate(
            client,
            `document.querySelector('a[href="/dashboard/games"]')?.click()`
        );
        await waitForState(
            () => evaluate(
                client,
                `location.pathname === '/dashboard/games' && document.body.innerText.includes('猜歌名')`
            ),
            '游戏中心加载数据库游戏'
        );
        await evaluate(client, `document.querySelector('.game-card')?.click()`);
        await waitForState(
            () => evaluate(
                client,
                `Boolean(document.querySelector('.game-dialog[open]'))`
            ),
            '打开游戏详情弹窗'
        );
        await evaluate(client, `document.querySelector('.game-dialog .dialog-close')?.click()`);

        await navigate(client, `${baseUrl}/dashboard/gifts`);
        if (expectGifts) {
            await waitForState(
                () => evaluate(
                    client,
                    `location.pathname === '/dashboard/gifts' && document.body.innerText.includes('累计礼金总额')`
                ),
                '父母角色进入礼金账本'
            );
            if (!giftGuestName) {
                throw new Error('父母礼金验收缺少 SMOKE_GIFT_GUEST');
            }
            await evaluate(
                client,
                `(() => {
                    const inputs = document.querySelectorAll('.gift-form-card input');
                    const valueSetter = Object.getOwnPropertyDescriptor(
                        HTMLInputElement.prototype,
                        'value'
                    ).set;
                    valueSetter.call(inputs[0], ${JSON.stringify(giftGuestName)});
                    inputs[0].dispatchEvent(new Event('input', { bubbles: true }));
                    valueSetter.call(inputs[1], '888');
                    inputs[1].dispatchEvent(new Event('input', { bubbles: true }));
                    valueSetter.call(inputs[2], '验收亲友');
                    inputs[2].dispatchEvent(new Event('input', { bubbles: true }));
                    document.querySelector('.gift-form-card form').requestSubmit();
                })()`
            );
            await waitForState(
                () => evaluate(client, `Boolean(document.querySelector('.gift-confirm[open]'))`),
                '礼金提交前确认弹窗'
            );
            await evaluate(
                client,
                `document.querySelector('.gift-confirm button[type="submit"]')?.click()`
            );
            await waitForState(
                () => evaluate(
                    client,
                    `document.body.innerText.includes(${JSON.stringify(giftGuestName)})`
                ),
                '礼金入账并更新记录列表'
            );
        } else {
            await waitForState(
                () => evaluate(client, `location.pathname === '/dashboard/tasks'`),
                '无礼金权限的角色被路由守卫拦截'
            );
        }

        await navigate(client, `${baseUrl}/dashboard/`);
        await waitForState(
            () => evaluate(client, `location.pathname === '/dashboard/tasks'`),
            '旧尾斜杠路径兼容'
        );

        console.log(JSON.stringify({
            status: 'ok',
            noFullReloadOnWelcomeNavigation: true,
            unauthenticatedDashboardRedirects: true,
            refreshCookieRestoresSession: true,
            reloadKeepsSession: true,
            accessTokenInLocalStorage: false,
            role: authenticatedState.role,
            taskCreateAndOptimisticComplete: true,
            familyTimelineShowsEvents: true,
            gameCenterLoadsAndOpens: true,
            giftsRouteBlockedForRole: expectGifts ? false : true,
            giftRecordCreated: expectGifts,
            festiveCanvasAndElderMode: expectCanvas,
            canvasFps: canvasFps === null ? null : Math.round(canvasFps),
            floatingAssistantDrawer: true,
            streamingAiReply: expectAiReply,
            legacyTrailingSlashRedirects: true
        }, null, 2));
    } finally {
        client?.close();
        browser.kill();
        await wait(800);
        try {
            rmSync(userDataDirectory, { recursive: true, force: true });
        } catch {
            // Browser may still be releasing temporary files.
        }
    }
}

main().catch((error) => {
    console.error(error);
    process.exitCode = 1;
});
