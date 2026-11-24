import { spawn, spawnSync } from 'node:child_process';
import {
    mkdtempSync,
    mkdirSync,
    readFileSync,
    readdirSync,
    rmSync,
    statSync,
    writeFileSync
} from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { gzipSync } from 'node:zlib';

const scriptDirectory = dirname(fileURLToPath(import.meta.url));
const frontendDirectory = resolve(scriptDirectory, '..');
const projectDirectory = resolve(frontendDirectory, '..');
const distDirectory = join(frontendDirectory, 'dist');
const viteCli = join(frontendDirectory, 'node_modules', 'vite', 'bin', 'vite.js');
const outputFile = join(
    projectDirectory,
    'docs',
    'baselines',
    process.env.BASELINE_OUTPUT_FILE || 'frontend-baseline-vue.json'
);
const previewPort = Number(process.env.BASELINE_PREVIEW_PORT || 4173);
const previewUrl = `http://127.0.0.1:${previewPort}`;
const externalBaseUrl = process.env.BASELINE_BASE_URL || null;
const baseUrl = externalBaseUrl || previewUrl;
const iterations = Number(process.env.BASELINE_ITERATIONS || 5);

const scenarios = [
    { name: 'welcome', path: '/' },
    { name: 'select-role', path: '/select-role' }
];

const devices = [
    {
        name: 'desktop',
        width: 1440,
        height: 900,
        deviceScaleFactor: 1,
        mobile: false,
        cpuThrottlingRate: 1
    },
    {
        name: 'mobile',
        width: 390,
        height: 844,
        deviceScaleFactor: 2,
        mobile: true,
        cpuThrottlingRate: 4
    }
];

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
    throw new Error('未找到 Edge/Chrome。可通过 BASELINE_BROWSER_PATH 指定浏览器。');
}

function wait(milliseconds) {
    return new Promise((resolvePromise) => {
        setTimeout(resolvePromise, milliseconds);
    });
}

async function waitForUrl(url, timeoutMs = 15000) {
    const deadline = Date.now() + timeoutMs;
    while (Date.now() < deadline) {
        try {
            const response = await fetch(url);
            if (response.ok) {
                return;
            }
        } catch {
            // Service is still starting.
        }
        await wait(150);
    }
    throw new Error(`等待服务超时：${url}`);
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

function walkFiles(directory) {
    const files = [];
    for (const entry of readdirSync(directory, { withFileTypes: true })) {
        const entryPath = join(directory, entry.name);
        if (entry.isDirectory()) {
            files.push(...walkFiles(entryPath));
        } else {
            files.push(entryPath);
        }
    }
    return files;
}

function measureBuild() {
    if (!statSync(viteCli).isFile()) {
        throw new Error('未安装前端依赖，请先在 frontend 目录执行 npm install。');
    }

    const buildStartedAt = performance.now();
    const result = spawnSync(process.execPath, [viteCli, 'build'], {
        cwd: frontendDirectory,
        encoding: 'utf8'
    });
    const buildDurationMs = performance.now() - buildStartedAt;
    if (result.status !== 0) {
        process.stderr.write(result.stdout || '');
        process.stderr.write(result.stderr || '');
        throw new Error(`前端构建失败，退出码 ${result.status}`);
    }

    const assets = walkFiles(distDirectory)
        .map((filePath) => {
            const content = readFileSync(filePath);
            return {
                path: relative(distDirectory, filePath).replaceAll('\\', '/'),
                bytes: content.length,
                gzipBytes: gzipSync(content).length
            };
        })
        .sort((left, right) => left.path.localeCompare(right.path));

    return {
        durationMs: Math.round(buildDurationMs),
        totalBytes: assets.reduce((sum, asset) => sum + asset.bytes, 0),
        totalGzipBytes: assets.reduce((sum, asset) => sum + asset.gzipBytes, 0),
        assets
    };
}

function startPreview() {
    const child = spawn(
        process.execPath,
        [
            viteCli,
            'preview',
            '--host',
            '127.0.0.1',
            '--port',
            String(previewPort),
            '--strictPort'
        ],
        {
            cwd: frontendDirectory,
            stdio: ['ignore', 'pipe', 'pipe']
        }
    );
    let output = '';
    child.stdout.on('data', (chunk) => {
        output += chunk.toString();
    });
    child.stderr.on('data', (chunk) => {
        output += chunk.toString();
    });
    child.getOutput = () => output;
    return child;
}

async function launchBrowser(browserPath) {
    const userDataDirectory = mkdtempSync(join(tmpdir(), 'wedding-perf-'));
    const child = spawn(
        browserPath,
        [
            '--headless=new',
            '--disable-background-networking',
            '--disable-default-apps',
            '--disable-extensions',
            '--disable-gpu',
            '--disable-sync',
            '--disable-breakpad',
            '--disable-crash-reporter',
            '--disable-software-rasterizer',
            '--metrics-recording-only',
            '--no-default-browser-check',
            '--no-first-run',
            '--no-sandbox',
            '--remote-allow-origins=*',
            '--remote-debugging-address=127.0.0.1',
            '--remote-debugging-port=0',
            `--user-data-dir=${userDataDirectory}`,
            'about:blank'
        ],
        {
            stdio: 'ignore',
            windowsHide: true
        }
    );

    try {
        const activePort = await waitForFile(join(userDataDirectory, 'DevToolsActivePort'));
        const [portLine] = activePort.trim().split(/\r?\n/);
        const remotePort = Number(portLine);
        if (!Number.isInteger(remotePort) || remotePort <= 0) {
            throw new Error(`无法识别浏览器调试端口：${portLine}`);
        }
        await waitForUrl(`http://127.0.0.1:${remotePort}/json/version`);
        return {
            child,
            remotePort,
            async close() {
                child.kill();
                await wait(800);
                try {
                    rmSync(userDataDirectory, { recursive: true, force: true });
                } catch {
                    // Browser may still be releasing temporary files.
                }
            }
        };
    } catch (error) {
        child.kill();
        rmSync(userDataDirectory, { recursive: true, force: true });
        throw error;
    }
}

class CdpClient {
    constructor(webSocketUrl) {
        this.nextId = 1;
        this.pending = new Map();
        this.listeners = new Map();
        this.socket = new WebSocket(webSocketUrl);
        this.opened = new Promise((resolvePromise, rejectPromise) => {
            this.socket.addEventListener('open', resolvePromise, { once: true });
            this.socket.addEventListener('error', rejectPromise, { once: true });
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
            const listeners = this.listeners.get(message.method);
            if (listeners) {
                for (const listener of listeners) {
                    listener(message.params);
                }
            }
        });
    }

    async send(method, params = {}, timeoutMs = 15000) {
        await this.opened;
        const id = this.nextId++;
        const response = new Promise((resolvePromise, rejectPromise) => {
            this.pending.set(id, { resolve: resolvePromise, reject: rejectPromise });
        });
        this.socket.send(JSON.stringify({ id, method, params }));
        let timer;
        const timeout = new Promise((resolvePromise, rejectPromise) => {
            timer = setTimeout(() => {
                this.pending.delete(id);
                rejectPromise(new Error(`CDP 命令超时：${method}`));
            }, timeoutMs);
        });
        try {
            return await Promise.race([response, timeout]);
        } finally {
            clearTimeout(timer);
        }
    }

    waitFor(method, timeoutMs = 15000) {
        return new Promise((resolvePromise, rejectPromise) => {
            const timer = setTimeout(() => {
                this.off(method, listener);
                rejectPromise(new Error(`等待浏览器事件超时：${method}`));
            }, timeoutMs);
            const listener = (params) => {
                clearTimeout(timer);
                this.off(method, listener);
                resolvePromise(params);
            };
            this.on(method, listener);
        });
    }

    on(method, listener) {
        const listeners = this.listeners.get(method) || new Set();
        listeners.add(listener);
        this.listeners.set(method, listeners);
    }

    off(method, listener) {
        this.listeners.get(method)?.delete(listener);
    }

    close() {
        this.socket.close();
    }
}

async function createTarget(browser, url) {
    const response = await fetch(
        `http://127.0.0.1:${browser.remotePort}/json/new?${encodeURIComponent(url)}`,
        { method: 'PUT' }
    );
    if (!response.ok) {
        throw new Error(`创建浏览器页面失败：HTTP ${response.status}`);
    }
    return response.json();
}

async function closeTarget(browser, targetId) {
    try {
        await fetch(`http://127.0.0.1:${browser.remotePort}/json/close/${targetId}`);
    } catch {
        // Target may already be closed.
    }
}

async function measureScenario(browser, scenario, device, iteration) {
    const target = await createTarget(browser, 'about:blank');
    const client = new CdpClient(target.webSocketDebuggerUrl);
    const runtimeErrors = [];
    client.on('Runtime.exceptionThrown', (params) => {
        runtimeErrors.push(
            params.exceptionDetails?.exception?.description
            || params.exceptionDetails?.text
            || 'Unknown runtime exception'
        );
    });
    client.on('Log.entryAdded', (params) => {
        if (params.entry?.level === 'error') {
            runtimeErrors.push(params.entry.text);
        }
    });

    try {
        await Promise.all([
            client.send('Page.enable'),
            client.send('Runtime.enable'),
            client.send('Network.enable'),
            client.send('Performance.enable'),
            client.send('Log.enable')
        ]);
        await client.send('Network.setCacheDisabled', { cacheDisabled: true });
        await client.send('Network.setBlockedURLs', {
            urls: ['https://fonts.googleapis.com/*', 'https://fonts.gstatic.com/*']
        });
        await client.send('Emulation.setDeviceMetricsOverride', {
            width: device.width,
            height: device.height,
            deviceScaleFactor: device.deviceScaleFactor,
            mobile: device.mobile
        });
        await client.send('Emulation.setCPUThrottlingRate', {
            rate: device.cpuThrottlingRate
        });
        await client.send('Page.addScriptToEvaluateOnNewDocument', {
            source: `
                window.__baselinePerformance = { lcp: 0, cls: 0 };
                try {
                    new PerformanceObserver(function (list) {
                        var entries = list.getEntries();
                        var last = entries[entries.length - 1];
                        if (last) window.__baselinePerformance.lcp = last.startTime;
                    }).observe({ type: 'largest-contentful-paint', buffered: true });
                    new PerformanceObserver(function (list) {
                        list.getEntries().forEach(function (entry) {
                            if (!entry.hadRecentInput) {
                                window.__baselinePerformance.cls += entry.value;
                            }
                        });
                    }).observe({ type: 'layout-shift', buffered: true });
                } catch (error) {
                    window.__baselinePerformance.observerError = String(error);
                }
            `
        });

        const loaded = client.waitFor('Page.loadEventFired');
        await client.send('Page.navigate', { url: `${baseUrl}${scenario.path}` });
        await loaded;
        await wait(1200);

        const evaluation = await client.send('Runtime.evaluate', {
            expression: `(() => {
                const navigation = performance.getEntriesByType('navigation')[0] || {};
                const resources = performance.getEntriesByType('resource');
                const paints = performance.getEntriesByType('paint');
                const resourceBytes = (predicate) => resources
                    .filter(predicate)
                    .reduce((sum, resource) => sum + (resource.transferSize || 0), 0);
                const fcp = paints.find((entry) => entry.name === 'first-contentful-paint');
                return {
                    ttfbMs: navigation.responseStart || 0,
                    domContentLoadedMs: navigation.domContentLoadedEventEnd || 0,
                    loadMs: navigation.loadEventEnd || 0,
                    fcpMs: fcp ? fcp.startTime : null,
                    lcpMs: window.__baselinePerformance?.lcp || null,
                    cls: window.__baselinePerformance?.cls || 0,
                    requestCount: resources.length + 1,
                    transferBytes: (navigation.transferSize || 0)
                        + resources.reduce((sum, resource) => sum + (resource.transferSize || 0), 0),
                    javascriptTransferBytes: resourceBytes((resource) =>
                        resource.name.endsWith('.js') || resource.initiatorType === 'script'),
                    cssTransferBytes: resourceBytes((resource) =>
                        resource.name.endsWith('.css') || resource.initiatorType === 'link'),
                    decodedBytes: (navigation.decodedBodySize || 0)
                        + resources.reduce((sum, resource) => sum + (resource.decodedBodySize || 0), 0),
                    routePath: window.location.pathname,
                    appTextLength: document.querySelector('#app')?.innerText?.length || 0,
                    appTextPreview: document.querySelector('#app')?.innerText?.slice(0, 180) || ''
                };
            })()`,
            returnByValue: true
        });
        return {
            iteration,
            ...evaluation.result.value,
            runtimeErrors
        };
    } finally {
        client.close();
        await closeTarget(browser, target.id);
    }
}

function median(values) {
    const sorted = [...values].sort((left, right) => left - right);
    const middle = Math.floor(sorted.length / 2);
    return sorted.length % 2 === 0
        ? (sorted[middle - 1] + sorted[middle]) / 2
        : sorted[middle];
}

function summarize(results) {
    const metricNames = [
        'ttfbMs',
        'domContentLoadedMs',
        'loadMs',
        'fcpMs',
        'lcpMs',
        'cls',
        'requestCount',
        'transferBytes',
        'javascriptTransferBytes',
        'cssTransferBytes',
        'decodedBytes'
    ];
    return Object.fromEntries(
        metricNames.map((name) => [
            name,
            median(
                results
                    .map((result) => result[name])
                    .filter((value) => typeof value === 'number')
            )
        ])
    );
}

async function main() {
    const browserPath = findBrowser();
    console.log(`构建前端并记录包体积：${browserPath}`);
    const build = measureBuild();

    const preview = externalBaseUrl ? null : startPreview();
    let browser;
    try {
        await waitForUrl(baseUrl);
        browser = await launchBrowser(browserPath);
        const measurements = [];

        for (const device of devices) {
            for (const scenario of scenarios) {
                const results = [];
                for (let iteration = 1; iteration <= iterations; iteration++) {
                    results.push(
                        await measureScenario(browser, scenario, device, iteration)
                    );
                }
                measurements.push({
                    scenario: scenario.name,
                    path: scenario.path,
                    device: device.name,
                    iterations,
                    results,
                    median: summarize(results)
                });
                console.log(
                    `完成 ${device.name}/${scenario.name}: ` +
                    `${Math.round(measurements.at(-1).median.loadMs)} ms load`
                );
            }
        }

        const report = {
            generatedAt: new Date().toISOString(),
            environment: {
                browser: browserPath,
                previewUrl: baseUrl,
                iterations,
                externalFontsBlocked: true,
                devices,
                nodeVersion: process.version
            },
            build,
            measurements
        };
        mkdirSync(dirname(outputFile), { recursive: true });
        writeFileSync(outputFile, `${JSON.stringify(report, null, 2)}\n`, 'utf8');
        console.log(`基线已写入：${outputFile}`);
    } finally {
        await browser?.close();
        preview?.kill();
    }
}

main().catch((error) => {
    console.error(error);
    process.exitCode = 1;
});
