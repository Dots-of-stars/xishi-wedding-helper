<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
import { useUiStore } from '../stores/ui';
import FestiveCanvas from '../components/decor/FestiveCanvas.vue';
import ChatAssistant from '../components/ai/ChatAssistant.vue';
import FeedbackWidget from '../components/feedback/FeedbackWidget.vue';

interface MenuItem {
    path: string;
    label: string;
    description: string;
    mark: string;
}

interface MobileNavItem {
    key: 'home' | 'tasks' | 'ai' | 'gifts' | 'activity' | 'profile';
    label: string;
    path?: string;
    mark: string;
}

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();
const ui = useUiStore();
const loggingOut = ref(false);
const mobileMenuOpen = ref(false);
const assistantRef = ref<{ openAssistant: () => void } | null>(null);

const isGroomBackground = computed(() => (
    auth.role === 'GROOM' && !ui.elderMode
));
const isBrideBackground = computed(() => (
    auth.role === 'BRIDE' && !ui.elderMode
));
const visualTheme = computed(() => {
    if (ui.elderMode) {
        return 'festive';
    }
    if (ui.themeOverride) {
        return ui.themeOverride;
    }
    if (auth.role === 'GROOM') {
        return 'blue';
    }
    if (auth.role === 'BRIDE') {
        return 'blush';
    }
    return 'festive';
});

const themeOptions = [
    { value: 'blush', label: '暖粉', color: '#d94d70' },
    { value: 'blue', label: '蓝调', color: '#587ec2' },
    { value: 'festive', label: '中式', color: '#b51f26' }
] as const;

const pageTitle = computed(() => {
    const pageTitles: Record<string, string> = {
        '/dashboard/home': '今日筹备',
        '/dashboard/tasks': '筹备清单',
        '/dashboard/gifts': '礼金簿',
        '/dashboard/activity': '家庭动态',
        '/dashboard/games': '喜宴互动',
        '/dashboard/feedback': '用户反馈'
    };
    return pageTitles[route.path] || '囍事帮';
});

const roleLabel = computed(() => {
    if (auth.profile?.customRole) {
        return auth.profile.customRole;
    }
    return ({
        GROOM: '新郎',
        BRIDE: '新娘',
        SIBLING: '兄弟姐妹',
        FATHER: '爸爸',
        MOTHER: '妈妈',
        HOST: '管理员',
        OTHER: '亲友'
    } as Record<string, string>)[auth.role] || '家庭成员';
});

const greeting = computed(() => {
    const hour = new Date().getHours();
    if (hour < 11) {
        return '早安';
    }
    if (hour < 14) {
        return '中午好';
    }
    if (hour < 18) {
        return '下午好';
    }
    return '晚上好';
});

const menuItems = computed<MenuItem[]>(() => {
    const home: MenuItem = {
        path: '/dashboard/home',
        label: '首页',
        description: '倒计时、今日待办与筹备进度',
        mark: '首页'.slice(0, 1)
    };
    const tasks: MenuItem = {
        path: '/dashboard/tasks',
        label: '筹备清单',
        description: '查看、创建并完成任务',
        mark: '任'
    };
    const games: MenuItem = {
        path: '/dashboard/games',
        label: '游戏中心',
        description: '互动游戏与 AI 主持词',
        mark: '乐'
    };
    const activity: MenuItem = {
        path: '/dashboard/activity',
        label: '家庭动态',
        description: '任务与礼金协作记录',
        mark: '动'
    };
    const gifts: MenuItem = {
        path: '/dashboard/gifts',
        label: '礼金账本',
        description: '父母专属礼金记录',
        mark: '礼'
    };
    const feedback: MenuItem = {
        path: '/dashboard/feedback',
        label: '用户反馈',
        description: '查看家庭成员建议',
        mark: '馈'
    };

    if (auth.role === 'SIBLING') {
        return [home, tasks, activity];
    }
    if (auth.role === 'FATHER' || auth.role === 'MOTHER') {
        return [home, tasks, gifts, activity, games];
    }
    if (auth.role === 'HOST') {
        return [home, tasks, activity, games, feedback];
    }
    return [home, tasks, activity, games];
});

const mobileNavItems = computed<MobileNavItem[]>(() => {
    const secondary: MobileNavItem = auth.role === 'FATHER' || auth.role === 'MOTHER'
        ? {
            key: 'gifts',
            label: '礼金',
            path: '/dashboard/gifts',
            mark: '礼'
        }
        : {
            key: 'activity',
            label: '动态',
            path: '/dashboard/activity',
            mark: '动'
        };
    return [
        { key: 'home', label: '首页', path: '/dashboard/home', mark: '首页'.slice(0, 1) },
        { key: 'tasks', label: '清单', path: '/dashboard/tasks', mark: '任' },
        { key: 'ai', label: '喜喜', mark: '喜' },
        secondary,
        { key: 'profile', label: '我的', mark: '我' }
    ];
});

async function logout(): Promise<void> {
    loggingOut.value = true;
    try {
        await auth.logout();
        await router.replace('/select-role');
    } finally {
        loggingOut.value = false;
    }
}

function closeMobileMenu(): void {
    mobileMenuOpen.value = false;
}

function toggleMobileMenu(): void {
    mobileMenuOpen.value = !mobileMenuOpen.value;
}

function openAssistant(): void {
    closeMobileMenu();
    assistantRef.value?.openAssistant();
}

function handleEscape(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
        closeMobileMenu();
    }
}

watch(
    () => route.fullPath,
    () => closeMobileMenu()
);

watch(mobileMenuOpen, (open) => {
    document.body.classList.toggle('mobile-nav-open', open);
});

onMounted(() => {
    document.addEventListener('keydown', handleEscape);
});

onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleEscape);
    document.body.classList.remove('mobile-nav-open');
});
</script>

<template>
    <FestiveCanvas :role="auth.role" />

    <button
        class="vue-mobile-overlay"
        :class="{ 'is-visible': mobileMenuOpen }"
        type="button"
        aria-label="关闭导航菜单"
        @click="closeMobileMenu"></button>

    <div
        class="vue-dashboard"
        :class="{
            'is-groom-bg': isGroomBackground,
            'is-bride-bg': isBrideBackground,
            'is-elder-mode': ui.elderMode
        }"
        :data-theme="visualTheme">
        <aside
            id="dashboard-sidebar"
            class="vue-sidebar"
            :class="{ 'is-mobile-open': mobileMenuOpen }">
            <button
                class="vue-mobile-close"
                type="button"
                aria-label="关闭导航菜单"
                @click="closeMobileMenu">
                ×
            </button>

            <div class="vue-brand">
                <span class="vue-brand-mark">囍</span>
                <div>
                    <strong>囍事帮</strong>
                    <small>XISHI WEDDING</small>
                </div>
            </div>

            <div class="vue-profile">
                <span class="vue-avatar">{{ auth.displayName.slice(0, 1) }}</span>
                <div>
                    <strong>{{ auth.displayName }}</strong>
                    <small>{{ roleLabel }} · 共同筹备</small>
                </div>
            </div>

            <nav class="vue-nav" aria-label="工作台导航">
                <RouterLink
                    v-for="item in menuItems"
                    :key="item.path"
                    :to="item.path"
                    :class="{ 'is-current': route.path === item.path }"
                    @click="closeMobileMenu">
                    <span class="vue-nav-mark">{{ item.mark }}</span>
                    <span>
                        <strong>{{ item.label }}</strong>
                        <small>{{ item.description }}</small>
                    </span>
                </RouterLink>
            </nav>

            <section class="vue-theme-switcher" aria-label="界面主题">
                <span>界面主题</span>
                <div>
                    <button
                        v-for="theme in themeOptions"
                        :key="theme.value"
                        type="button"
                        :class="{ 'is-active': visualTheme === theme.value }"
                        :aria-label="`切换到${theme.label}主题`"
                        @click="ui.setVisualTheme(theme.value)">
                        <i :style="{ background: theme.color }"></i>
                        {{ theme.label }}
                    </button>
                </div>
                <button
                    v-if="ui.themeOverride"
                    class="theme-auto"
                    type="button"
                    @click="ui.setVisualTheme(null)">
                    恢复角色默认主题
                </button>
            </section>

            <button class="vue-assistant-link" type="button" @click="openAssistant">
                <span>✦</span>
                <span>
                    <strong>问问喜喜</strong>
                    <small>唤起智能助手</small>
                </span>
            </button>

            <div class="vue-sidebar-tools" @click="closeMobileMenu">
                <FeedbackWidget />
            </div>

            <button class="vue-logout" type="button" :disabled="loggingOut" @click="logout">
                {{ loggingOut ? '正在退出...' : '退出登录' }}
            </button>
        </aside>

        <main class="vue-dashboard-main">
            <header class="vue-dashboard-header">
                <div class="vue-mobile-brand">
                    <span class="vue-brand-mark">囍</span>
                    <span>
                        <small>{{ roleLabel }} · 共同筹备</small>
                        <strong>{{ pageTitle }}</strong>
                    </span>
                </div>
                <div class="vue-page-heading">
                    <p>{{ pageTitle === '今日筹备' ? 'WEDDING DAY' : 'WEDDING WORKSPACE' }}</p>
                    <h1>{{ pageTitle }}</h1>
                </div>
                <div class="vue-header-actions">
                    <button
                        class="vue-elder-toggle"
                        :class="{ 'is-active': ui.elderMode }"
                        type="button"
                        :aria-pressed="ui.elderMode"
                        @click="ui.toggleElderMode">
                        {{ ui.elderMode ? '标准模式' : '长辈模式' }}
                    </button>
                    <span class="vue-role-badge">{{ roleLabel }}</span>
                </div>
            </header>

            <RouterView v-slot="{ Component }">
                <Transition name="module-page" mode="out-in">
                    <component :is="Component" @open-assistant="openAssistant" />
                </Transition>
            </RouterView>
        </main>

        <nav class="vue-mobile-dock" aria-label="移动端导航">
            <template v-for="item in mobileNavItems" :key="item.key">
                <button
                    v-if="item.key === 'profile'"
                    class="dock-item dock-profile"
                    type="button"
                    aria-label="打开导航菜单"
                    :aria-expanded="mobileMenuOpen"
                    @click="toggleMobileMenu">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="8" r="3.2" />
                        <path d="M5.5 20c.5-4 2.7-6 6.5-6s6 2 6.5 6" />
                    </svg>
                    <span>{{ item.label }}</span>
                </button>
                <button
                    v-else-if="item.key === 'ai'"
                    class="dock-ai"
                    type="button"
                    aria-label="打开智能助手"
                    @click="openAssistant">
                    <span class="dock-ai-halo"></span>
                    <svg viewBox="0 0 32 32" aria-hidden="true">
                        <path d="M16 3c1.2 6 4.3 9.1 10 10-5.7 1.2-8.8 4.3-10 10-1.2-5.7-4.3-8.8-10-10 5.7-.9 8.8-4 10-10Z" />
                    </svg>
                    <span>{{ item.label }}</span>
                </button>
                <RouterLink
                    v-else-if="item.path"
                    class="dock-item"
                    :class="{ 'is-active': route.path === item.path }"
                    :to="item.path">
                    <svg v-if="item.key === 'home'" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3.5 10.5 12 3l8.5 7.5V21h-6v-6h-5v6h-6z" />
                    </svg>
                    <svg v-else-if="item.key === 'tasks'" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M4 6h16M4 12h16M4 18h16" />
                    </svg>
                    <svg v-else-if="item.key === 'gifts'" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M4 9h16v11H4zM2.5 6.5h19V10h-19zM12 6.5V20M7 3.5c2.5 0 5 3 5 3s-4.5.5-5-1c-.3-.9 0-2 0-2ZM17 3.5c-2.5 0-5 3-5 3s4.5.5 5-1c.3-.9 0-2 0-2Z" />
                    </svg>
                    <svg v-else viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M5 12h3l2-5 4 10 2-5h3" />
                        <circle cx="12" cy="12" r="9" />
                    </svg>
                    <span>{{ item.label }}</span>
                </RouterLink>
            </template>
        </nav>
        <ChatAssistant ref="assistantRef" />
    </div>
</template>

<style scoped>
.vue-dashboard {
    --app-display-font: "KaiTi", "STKaiti", "Songti SC", serif;
    --app-bg: #f7f6f2;
    --app-surface: #ffffff;
    --app-surface-2: #f6f2ed;
    --app-text: #312428;
    --app-muted: #6b5560;
    --app-primary: #d94d70;
    --app-primary-ink: #b63155;
    --app-primary-soft: #ffe4eb;
    --app-line: rgba(120, 67, 83, 0.12);
    --app-line-strong: rgba(120, 67, 83, 0.24);
    --app-shadow: rgba(102, 52, 68, 0.08);
    --app-shadow-strong: rgba(102, 52, 68, 0.16);
    --app-hero-bg: linear-gradient(rgba(60, 30, 70, 0.34), rgba(60, 30, 70, 0.34)), linear-gradient(145deg, #ed6f8d, #cf476d);
    --app-hero-text: #fff9fb;
    --app-hero-muted: #fff9fb;
    --app-hero-line: rgba(255, 255, 255, 0.22);
    --app-hero-track: rgba(255, 255, 255, 0.2);
    --app-hero-progress: rgba(255, 255, 255, 0.92);
    min-height: 100vh;
    display: grid;
    grid-template-columns: 270px minmax(0, 1fr);
    color: var(--app-text);
    background:
        radial-gradient(circle at 88% 4%, color-mix(in srgb, var(--app-primary) 12%, transparent), transparent 32rem),
        var(--app-bg);
}

.vue-dashboard[data-theme="blue"] {
    --app-bg: #eef4fb;
    --app-surface: #ffffff;
    --app-surface-2: #edf4fc;
    --app-text: #203550;
    --app-muted: #526884;
    --app-primary: #587ec2;
    --app-primary-ink: #294f8f;
    --app-primary-soft: #e2ecfb;
    --app-line: rgba(55, 89, 139, 0.13);
    --app-line-strong: rgba(55, 89, 139, 0.25);
    --app-shadow: rgba(27, 58, 102, 0.08);
    --app-shadow-strong: rgba(27, 58, 102, 0.17);
    --app-hero-bg:
        linear-gradient(rgba(22, 35, 61, 0.18), rgba(22, 35, 61, 0.18)),
        radial-gradient(circle at 88% 18%, rgba(255, 240, 196, 0.2), transparent 9rem),
        linear-gradient(145deg, #5279bd, #253f6d);
    --app-hero-text: #f7fbff;
    --app-hero-muted: #ecf6ff;
    --app-hero-line: rgba(227, 241, 255, 0.24);
    --app-hero-track: rgba(255, 255, 255, 0.18);
    --app-hero-progress: #fff0c4;
}

.vue-dashboard[data-theme="festive"] {
    --app-bg: #f8f0df;
    --app-surface: #fffaf0;
    --app-surface-2: #f8ecd1;
    --app-text: #3c2620;
    --app-muted: #725547;
    --app-primary: #b51f26;
    --app-primary-ink: #8d1016;
    --app-primary-soft: #f7dfb2;
    --app-line: rgba(128, 73, 38, 0.14);
    --app-line-strong: rgba(128, 73, 38, 0.28);
    --app-shadow: rgba(92, 42, 17, 0.09);
    --app-shadow-strong: rgba(92, 42, 17, 0.19);
    --app-hero-bg:
        radial-gradient(circle at 85% 18%, rgba(240, 196, 93, 0.18), transparent 9rem),
        linear-gradient(145deg, #8b1118, #5d080d);
    --app-hero-text: #fff2cf;
    --app-hero-muted: rgba(255, 239, 194, 0.72);
    --app-hero-line: rgba(244, 204, 106, 0.24);
    --app-hero-track: rgba(255, 255, 255, 0.14);
    --app-hero-progress: #e5b34e;
}

.vue-sidebar {
    position: sticky;
    top: 0;
    z-index: 40;
    height: 100vh;
    display: flex;
    flex-direction: column;
    gap: 20px;
    padding: 25px 19px;
    overflow-y: auto;
    color: #672b3d;
    border-right: 1px solid rgba(185, 100, 130, 0.14);
    background:
        radial-gradient(circle at 18% 2%, rgba(255, 255, 255, 0.9), transparent 20rem),
        linear-gradient(165deg, #fff9fb, #f7d7e2);
    box-shadow: 16px 0 48px rgba(133, 56, 80, 0.1);
}

.vue-dashboard[data-theme="blue"] .vue-sidebar {
    color: #eef6ff;
    border-right-color: rgba(189, 219, 250, 0.18);
    background:
        radial-gradient(circle at 18% 4%, rgba(186, 218, 255, 0.2), transparent 19rem),
        linear-gradient(165deg, #172e4d, #071321);
    box-shadow: 16px 0 54px rgba(0, 7, 18, 0.28);
}

.vue-dashboard[data-theme="festive"] .vue-sidebar {
    color: #fff1c9;
    border-right-color: rgba(244, 204, 106, 0.2);
    background:
        radial-gradient(circle at 20% 0, rgba(255, 215, 106, 0.14), transparent 18rem),
        linear-gradient(165deg, #8b1118, #5b070c);
    box-shadow: 16px 0 50px rgba(74, 8, 12, 0.17);
}

.vue-brand,
.vue-profile {
    display: flex;
    align-items: center;
    gap: 12px;
}

.vue-brand {
    padding-right: 28px;
}

.vue-brand-mark {
    width: 46px;
    height: 46px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border: 1px solid rgba(171, 65, 99, 0.24);
    border-radius: 15px;
    color: #a33454;
    background: rgba(255, 255, 255, 0.52);
    font-family: var(--app-display-font);
    font-size: 25px;
}

.vue-dashboard[data-theme="blue"] .vue-brand-mark {
    color: #f0f7ff;
    border-color: rgba(204, 229, 255, 0.32);
    background: rgba(187, 218, 255, 0.1);
}

.vue-dashboard[data-theme="festive"] .vue-brand-mark {
    color: #ffe4a0;
    border-color: rgba(255, 222, 130, 0.4);
    background: rgba(255, 255, 255, 0.07);
}

.vue-brand strong,
.vue-profile strong {
    display: block;
    font-size: 17px;
}

.vue-brand small,
.vue-profile small {
    display: block;
    margin-top: 2px;
    color: color-mix(in srgb, currentColor 62%, transparent);
    font-size: 12px;
    letter-spacing: 0.08em;
}

.vue-profile {
    padding: 14px;
    border: 1px solid color-mix(in srgb, currentColor 14%, transparent);
    border-radius: 18px;
    background: color-mix(in srgb, var(--app-surface) 22%, transparent);
}

.vue-avatar {
    width: 42px;
    height: 42px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 50%;
    color: #fff8fb;
    background: linear-gradient(145deg, #da6484, #a43252);
    font-weight: 800;
}

.vue-dashboard[data-theme="blue"] .vue-avatar {
    color: #0c2137;
    background: linear-gradient(145deg, #f4f9ff, #a9c9e8);
}

.vue-dashboard[data-theme="festive"] .vue-avatar {
    color: #7d0911;
    background: linear-gradient(145deg, #fff0b6, #d9a53d);
}

.vue-nav {
    display: grid;
    gap: 7px;
}

.vue-nav a,
.vue-assistant-link {
    display: flex;
    align-items: center;
    gap: 11px;
    width: 100%;
    padding: 11px 12px;
    border: 1px solid transparent;
    border-radius: 15px;
    color: color-mix(in srgb, currentColor 76%, transparent);
    text-align: left;
    text-decoration: none;
    background: transparent;
    cursor: pointer;
    transition: 160ms ease;
}

.vue-theme-switcher {
    display: grid;
    gap: 8px;
    padding: 11px 12px;
    border: 1px solid color-mix(in srgb, currentColor 12%, transparent);
    border-radius: 15px;
    background: color-mix(in srgb, var(--app-surface) 18%, transparent);
}

.vue-theme-switcher > span {
    color: color-mix(in srgb, currentColor 58%, transparent);
    font-size: 12px;
    letter-spacing: 0.12em;
}

.vue-theme-switcher > div {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 5px;
}

.vue-theme-switcher button {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 4px;
    min-height: 44px;
    padding: 0 6px;
    border: 1px solid color-mix(in srgb, currentColor 12%, transparent);
    border-radius: 9px;
    color: inherit;
    background: transparent;
    font-size: 12px;
    cursor: pointer;
}

.vue-theme-switcher button.is-active {
    border-color: color-mix(in srgb, currentColor 30%, transparent);
    background: color-mix(in srgb, var(--app-surface) 45%, transparent);
}

.vue-theme-switcher button i {
    width: 7px;
    height: 7px;
    border-radius: 50%;
}

.vue-theme-switcher .theme-auto {
    width: 100%;
}

.vue-nav a:hover,
.vue-assistant-link:hover {
    color: currentColor;
    border-color: color-mix(in srgb, currentColor 14%, transparent);
    background: color-mix(in srgb, var(--app-surface) 34%, transparent);
    transform: translateX(3px);
}

.vue-nav a.is-current {
    color: currentColor;
    border-color: color-mix(in srgb, currentColor 24%, transparent);
    background: color-mix(in srgb, var(--app-surface) 48%, transparent);
    box-shadow: inset 3px 0 0 var(--app-primary);
}

.vue-nav-mark,
.vue-assistant-link > span:first-child {
    width: 34px;
    height: 34px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 11px;
    color: #fff6fa;
    background: linear-gradient(145deg, #d86584, #9f2f4f);
    font-family: var(--app-display-font);
    font-weight: 800;
}

.vue-dashboard[data-theme="blue"] .vue-nav-mark,
.vue-dashboard[data-theme="blue"] .vue-assistant-link > span:first-child {
    color: #102840;
    background: linear-gradient(145deg, #f4f9ff, #a9c9e8);
}

.vue-dashboard[data-theme="festive"] .vue-nav-mark,
.vue-dashboard[data-theme="festive"] .vue-assistant-link > span:first-child {
    color: #7d0911;
    background: #f0ca6e;
}

.vue-nav strong,
.vue-nav small,
.vue-assistant-link strong,
.vue-assistant-link small {
    display: block;
}

.vue-nav strong,
.vue-assistant-link strong {
    font-size: 13px;
}

.vue-nav small,
.vue-assistant-link small {
    margin-top: 2px;
    color: color-mix(in srgb, currentColor 55%, transparent);
    font-size: 12px;
}

.vue-assistant-link {
    margin-top: 2px;
    border-color: color-mix(in srgb, currentColor 14%, transparent);
    background: color-mix(in srgb, var(--app-surface) 26%, transparent);
}

.vue-sidebar-tools {
    margin-top: auto;
}

.vue-logout {
    min-height: 44px;
    border: 1px solid color-mix(in srgb, currentColor 20%, transparent);
    border-radius: 14px;
    color: inherit;
    background: color-mix(in srgb, var(--app-surface) 18%, transparent);
    cursor: pointer;
}

.vue-dashboard-main {
    min-width: 0;
    padding: clamp(20px, 3.4vw, 46px);
}

.vue-dashboard-main > :deep(*) {
    width: min(100%, 1120px);
    margin-inline: auto;
}

.vue-dashboard-header {
    width: min(100%, 1120px);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    margin: 0 auto 24px;
}

.vue-page-heading p {
    margin: 0 0 7px;
    color: var(--app-primary);
    font-size: 12px;
    font-weight: 800;
    letter-spacing: 0.2em;
}

.vue-page-heading h1 {
    margin: 0;
    color: var(--app-text);
    font-family: var(--app-display-font);
    font-size: clamp(1.8rem, 4vw, 3rem);
    font-weight: 500;
}

.vue-mobile-brand {
    display: none;
}

.vue-header-actions {
    display: flex;
    align-items: center;
    gap: 9px;
}

.vue-role-badge,
.vue-elder-toggle {
    min-height: 44px;
    padding: 0 13px;
    border: 1px solid var(--app-line);
    border-radius: 999px;
    color: var(--app-text);
    background: color-mix(in srgb, var(--app-surface) 86%, transparent);
    backdrop-filter: blur(10px);
}

.vue-elder-toggle {
    cursor: pointer;
}

.vue-elder-toggle.is-active {
    color: var(--app-hero-text);
    border-color: transparent;
    background: var(--app-primary);
}

.vue-mobile-overlay,
.vue-mobile-close,
.vue-mobile-dock {
    display: none;
}

.module-page-enter-active,
.module-page-leave-active {
    transition:
        opacity 160ms ease,
        transform 160ms ease;
}

.module-page-enter-from {
    opacity: 0;
    transform: translateY(7px);
}

.module-page-leave-to {
    opacity: 0;
    transform: translateY(-4px);
}

.vue-dashboard.is-elder-mode {
    font-size: 18px;
}

@media (max-width: 860px) {
    .vue-dashboard {
        display: block;
        min-height: 100dvh;
    }

    .vue-sidebar {
        position: fixed;
        inset: 0 auto 0 0;
        z-index: 120;
        width: min(86vw, 320px);
        height: 100dvh;
        padding: 22px 18px 28px;
        transform: translateX(-105%);
        visibility: hidden;
        pointer-events: none;
        transition:
            transform 240ms cubic-bezier(0.2, 0.9, 0.25, 1),
            visibility 240ms;
    }

    .vue-sidebar.is-mobile-open {
        transform: translateX(0);
        visibility: visible;
        pointer-events: auto;
    }

    .vue-mobile-overlay {
        position: fixed;
        inset: 0;
        z-index: 115;
        display: block;
        border: 0;
        opacity: 0;
        pointer-events: none;
        background: rgba(35, 18, 26, 0.44);
        backdrop-filter: blur(3px);
        transition: opacity 220ms ease;
    }

    .vue-mobile-overlay.is-visible {
        opacity: 1;
        pointer-events: auto;
    }

    .vue-mobile-close {
        position: absolute;
        top: 14px;
        right: 14px;
        z-index: 2;
        display: grid;
        width: 44px;
        height: 44px;
        place-items: center;
        border: 1px solid color-mix(in srgb, currentColor 18%, transparent);
        border-radius: 50%;
        color: inherit;
        background: color-mix(in srgb, var(--app-surface) 18%, transparent);
        font-size: 22px;
        cursor: pointer;
    }

    .vue-dashboard-main {
        min-height: 100dvh;
        padding: 13px 15px 104px;
    }

    .vue-mobile-brand {
        width: min(100%, 720px);
        display: flex;
        align-items: center;
        gap: 11px;
        margin: 0 auto 19px;
        padding: 0 1px;
    }

    .vue-dashboard-header {
        width: min(100%, 720px);
        display: flex;
        margin: 0 auto 19px;
    }

    .vue-page-heading,
    .vue-header-actions {
        display: none;
    }

    .vue-mobile-brand .vue-brand-mark {
        width: 42px;
        height: 42px;
        border-color: var(--app-line);
        color: var(--app-primary-ink);
        background: var(--app-primary-soft);
        font-size: 22px;
    }

    .vue-mobile-brand small,
    .vue-mobile-brand strong {
        display: block;
    }

    .vue-mobile-brand small {
        color: var(--app-muted);
        font-size: 12px;
    }

    .vue-mobile-brand strong {
        margin-top: 2px;
        color: var(--app-text);
        font-family: var(--app-display-font);
        font-size: 18px;
    }

    .vue-mobile-dock {
        position: fixed;
        right: 12px;
        bottom: max(10px, env(safe-area-inset-bottom));
        left: 12px;
        z-index: 90;
        display: grid;
        grid-template-columns: repeat(5, minmax(0, 1fr));
        align-items: end;
        min-height: 77px;
        padding: 8px 6px 7px;
        border: 1px solid var(--app-line);
        border-radius: 24px;
        background: color-mix(in srgb, var(--app-surface) 88%, transparent);
        box-shadow: 0 18px 45px var(--app-shadow-strong);
        backdrop-filter: blur(20px) saturate(1.25);
    }

    .dock-item,
    .dock-ai {
        display: grid;
        justify-items: center;
        gap: 3px;
        min-width: 0;
        min-height: 44px;
        padding: 4px 1px;
        border: 0;
        color: var(--app-muted);
        text-decoration: none;
        background: transparent;
        font-size: 12px;
        cursor: pointer;
    }

    .dock-item svg,
    .dock-ai svg {
        width: 23px;
        height: 23px;
        fill: none;
        stroke: currentColor;
        stroke-width: 1.65;
        stroke-linecap: round;
        stroke-linejoin: round;
    }

    .dock-item.is-active {
        color: var(--app-primary);
        font-weight: 800;
    }

    .dock-ai {
        position: relative;
        z-index: 2;
        align-self: stretch;
        justify-content: center;
        margin-top: -30px;
        color: var(--app-hero-text);
    }

    .dock-ai svg {
        position: relative;
        z-index: 1;
        width: 29px;
        height: 29px;
        fill: currentColor;
        stroke: none;
    }

    .dock-ai::before {
        position: absolute;
        top: 0;
        left: 50%;
        width: 55px;
        height: 55px;
        border: 4px solid color-mix(in srgb, var(--app-surface) 92%, transparent);
        border-radius: 50%;
        background: var(--app-primary);
        box-shadow: 0 11px 24px color-mix(in srgb, var(--app-primary) 34%, transparent);
        content: "";
        transform: translateX(-50%);
    }

    .dock-ai span:last-child {
        margin-top: 34px;
        color: var(--app-muted);
    }

    .dock-ai-halo {
        position: absolute;
        top: -7px;
        left: 50%;
        width: 70px;
        height: 70px;
        border-radius: 50%;
        background: color-mix(in srgb, var(--app-primary) 18%, transparent);
        filter: blur(12px);
        transform: translateX(-50%);
    }

    :global(body.mobile-nav-open) {
        overflow: hidden;
    }
}
</style>
