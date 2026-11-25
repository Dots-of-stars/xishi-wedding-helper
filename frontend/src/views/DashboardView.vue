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

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();
const ui = useUiStore();
const loggingOut = ref(false);
const mobileMenuOpen = ref(false);
const isGroomBackground = computed(() => (
    auth.role === 'GROOM' && !ui.elderMode
));
const isBrideBackground = computed(() => (
    auth.role === 'BRIDE' && !ui.elderMode
));

const pageTitle = computed(() => {
    if (auth.role === 'GROOM' || auth.role === 'BRIDE') {
        return '新人总览';
    }
    if (auth.role === 'SIBLING') {
        return '兄弟姐妹代办';
    }
    if (auth.role === 'FATHER' || auth.role === 'MOTHER') {
        return '长辈工作台';
    }
    return '家庭管理工作台';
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

const menuItems = computed<MenuItem[]>(() => {
    const tasks: MenuItem = {
        path: '/dashboard/tasks',
        label: '任务管理',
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
        return [tasks, activity];
    }
    if (auth.role === 'FATHER' || auth.role === 'MOTHER') {
        return [tasks, activity, games, gifts];
    }
    if (auth.role === 'HOST') {
        return [tasks, activity, games, feedback];
    }
    return [tasks, activity, games];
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
        class="vue-mobile-menu-toggle"
        type="button"
        aria-controls="dashboard-sidebar"
        :aria-expanded="mobileMenuOpen"
        aria-label="打开导航菜单"
        @click="toggleMobileMenu">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
            <path d="M4 7h16M4 12h16M4 17h16" />
        </svg>
        <span>菜单</span>
    </button>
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
        }">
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
                    <small>婚礼协作工作台</small>
                </div>
            </div>

            <div class="vue-profile">
                <span class="vue-avatar">{{ auth.displayName.slice(0, 1) }}</span>
                <div>
                    <strong>{{ auth.displayName }}</strong>
                    <small>{{ roleLabel }}</small>
                </div>
            </div>

            <nav class="vue-nav" aria-label="工作台导航">
                <RouterLink
                    v-for="item in menuItems"
                    :key="item.path"
                    :to="item.path"
                    @click="closeMobileMenu">
                    <span class="vue-nav-mark">{{ item.mark }}</span>
                    <span>
                        <strong>{{ item.label }}</strong>
                        <small>{{ item.description }}</small>
                    </span>
                </RouterLink>
            </nav>

            <div class="vue-sidebar-tools" @click="closeMobileMenu">
                <FeedbackWidget />
            </div>

            <button class="vue-logout" type="button" :disabled="loggingOut" @click="logout">
                {{ loggingOut ? '正在退出...' : '退出登录' }}
            </button>
        </aside>

        <main class="vue-dashboard-main">
            <header class="vue-dashboard-header">
                <div>
                    <p>WEDDING COMMAND CENTER</p>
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
                    <component :is="Component" />
                </Transition>
            </RouterView>
        </main>
    </div>
    <ChatAssistant />
</template>

<style scoped>
.vue-dashboard {
    min-height: 100vh;
    display: grid;
    grid-template-columns: 280px minmax(0, 1fr);
    color: #3f1717;
    background:
        radial-gradient(circle at 85% 5%, rgba(211, 47, 47, 0.12), transparent 28rem),
        #f7f3ed;
}

.vue-dashboard.is-groom-bg,
.vue-dashboard.is-bride-bg {
    background: transparent;
}

.vue-dashboard.is-groom-bg {
    color: #eef6ff;
}

.vue-dashboard.is-groom-bg .vue-sidebar {
    color: #eef6ff;
    border-right: 1px solid rgba(189, 219, 250, 0.18);
    background:
        radial-gradient(circle at 18% 4%, rgba(186, 218, 255, 0.2), transparent 19rem),
        linear-gradient(165deg, rgba(18, 39, 65, 0.98), rgba(3, 10, 20, 0.99));
    box-shadow: 16px 0 54px rgba(0, 7, 18, 0.36);
}

.vue-dashboard.is-groom-bg .vue-brand-mark {
    color: #e5f2ff;
    border-color: rgba(204, 229, 255, 0.42);
    background: rgba(187, 218, 255, 0.1);
}

.vue-dashboard.is-groom-bg .vue-brand small,
.vue-dashboard.is-groom-bg .vue-profile small,
.vue-dashboard.is-groom-bg .vue-nav small {
    color: rgba(217, 235, 255, 0.66);
}

.vue-dashboard.is-groom-bg .vue-profile {
    border-color: rgba(196, 224, 255, 0.18);
    background: rgba(153, 196, 239, 0.08);
}

.vue-dashboard.is-groom-bg .vue-avatar,
.vue-dashboard.is-groom-bg .vue-nav-mark {
    color: #0c2137;
    background: linear-gradient(145deg, #f4f9ff, #a9c9e8);
}

.vue-dashboard.is-groom-bg .vue-nav a {
    color: rgba(226, 241, 255, 0.74);
}

.vue-dashboard.is-groom-bg .vue-nav a:hover,
.vue-dashboard.is-groom-bg .vue-nav a.router-link-active {
    color: #f4f9ff;
    border-color: rgba(188, 220, 252, 0.25);
    background: rgba(160, 203, 246, 0.13);
}

.vue-dashboard.is-groom-bg .vue-logout,
.vue-dashboard.is-groom-bg .vue-sidebar :deep(.feedback-trigger) {
    color: #e3f0ff;
    border-color: rgba(190, 221, 252, 0.24);
    background: rgba(148, 190, 232, 0.08);
}

.vue-dashboard.is-bride-bg .vue-sidebar {
    color: #672b3d;
    border-right: 1px solid rgba(185, 100, 130, 0.16);
    background:
        radial-gradient(circle at 17% 2%, rgba(255, 255, 255, 0.86), transparent 20rem),
        linear-gradient(165deg, rgba(255, 246, 249, 0.96), rgba(247, 211, 224, 0.96));
    box-shadow: 16px 0 48px rgba(133, 56, 80, 0.13);
}

.vue-dashboard.is-bride-bg .vue-brand-mark {
    color: #9f3554;
    border-color: rgba(177, 75, 105, 0.28);
    background: rgba(255, 255, 255, 0.56);
}

.vue-dashboard.is-bride-bg .vue-brand small,
.vue-dashboard.is-bride-bg .vue-profile small,
.vue-dashboard.is-bride-bg .vue-nav small {
    color: rgba(104, 43, 61, 0.62);
}

.vue-dashboard.is-bride-bg .vue-profile {
    border-color: rgba(180, 92, 120, 0.15);
    background: rgba(255, 255, 255, 0.45);
}

.vue-dashboard.is-bride-bg .vue-avatar,
.vue-dashboard.is-bride-bg .vue-nav-mark {
    color: #fff7fa;
    background: linear-gradient(145deg, #d86483, #9f2f4f);
}

.vue-dashboard.is-bride-bg .vue-nav a {
    color: rgba(102, 41, 59, 0.76);
}

.vue-dashboard.is-bride-bg .vue-nav a:hover,
.vue-dashboard.is-bride-bg .vue-nav a.router-link-active {
    color: #5b2032;
    border-color: rgba(177, 75, 105, 0.2);
    background: rgba(255, 255, 255, 0.58);
}

.vue-dashboard.is-bride-bg .vue-logout,
.vue-dashboard.is-bride-bg .vue-sidebar :deep(.feedback-trigger) {
    color: #812d47;
    border-color: rgba(168, 68, 98, 0.22);
    background: rgba(255, 255, 255, 0.45);
}

.vue-dashboard.is-groom-bg .vue-dashboard-header h1 {
    color: #f3f8ff;
    text-shadow: 0 8px 28px rgba(0, 0, 0, 0.35);
}

.vue-dashboard.is-groom-bg .vue-dashboard-header p {
    color: #b9d3ef;
}

.vue-dashboard.is-groom-bg .vue-role-badge,
.vue-dashboard.is-groom-bg .vue-elder-toggle {
    border-color: rgba(204, 228, 255, 0.28);
    color: #edf6ff;
    background: rgba(9, 20, 35, 0.62);
    backdrop-filter: blur(8px);
}

.vue-sidebar {
    position: sticky;
    top: 0;
    height: 100vh;
    display: flex;
    flex-direction: column;
    gap: 28px;
    padding: 26px 20px;
    color: #fff7dd;
    background:
        radial-gradient(circle at 20% 0, rgba(255, 215, 106, 0.18), transparent 18rem),
        linear-gradient(165deg, #9e1118, #72050b);
    box-shadow: 16px 0 50px rgba(74, 8, 12, 0.17);
}

.vue-mobile-menu-toggle,
.vue-mobile-overlay,
.vue-mobile-close {
    display: none;
}

.vue-sidebar-tools {
    display: grid;
}

.vue-brand,
.vue-profile {
    display: flex;
    align-items: center;
    gap: 12px;
}

.vue-brand-mark {
    width: 48px;
    height: 48px;
    display: grid;
    place-items: center;
    border: 1px solid rgba(255, 222, 130, 0.55);
    border-radius: 16px;
    color: #ffe59a;
    font-family: "KaiTi", "STKaiti", serif;
    font-size: 28px;
    background: rgba(255, 255, 255, 0.08);
}

.vue-brand strong,
.vue-profile strong {
    display: block;
    font-size: 18px;
}

.vue-brand small,
.vue-profile small {
    color: rgba(255, 247, 221, 0.66);
    font-size: 12px;
}

.vue-profile {
    padding: 16px;
    border: 1px solid rgba(255, 222, 130, 0.18);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.07);
}

.vue-avatar {
    width: 42px;
    height: 42px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    color: #7d0911;
    background: linear-gradient(145deg, #fff0b6, #d9a53d);
    font-weight: 800;
}

.vue-nav {
    display: grid;
    gap: 10px;
}

.vue-nav a {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px;
    border: 1px solid transparent;
    border-radius: 16px;
    color: rgba(255, 247, 221, 0.78);
    text-decoration: none;
    transition: 160ms ease;
}

.vue-nav a:hover,
.vue-nav a.router-link-active {
    color: #fff7dd;
    border-color: rgba(255, 222, 130, 0.26);
    background: rgba(255, 255, 255, 0.1);
    transform: translateX(3px);
}

.vue-nav-mark {
    width: 34px;
    height: 34px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 11px;
    color: #7d0911;
    background: #f0ca6e;
    font-family: "KaiTi", "STKaiti", serif;
    font-weight: 800;
}

.vue-nav strong,
.vue-nav small {
    display: block;
}

.vue-nav small {
    margin-top: 3px;
    color: rgba(255, 247, 221, 0.58);
    font-size: 11px;
}

.vue-logout {
    min-height: 46px;
    margin-top: auto;
    border: 1px solid rgba(255, 222, 130, 0.32);
    border-radius: 14px;
    color: #ffe59a;
    background: rgba(0, 0, 0, 0.12);
    cursor: pointer;
}

.vue-dashboard-main {
    min-width: 0;
    padding: clamp(22px, 4vw, 52px);
}

.vue-dashboard-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 20px;
    margin-bottom: 28px;
}

.vue-dashboard-header p {
    margin: 0 0 8px;
    color: #a5683f;
    font-size: 10px;
    letter-spacing: 0.18em;
}

.vue-dashboard-header h1 {
    margin: 0;
    font-family: "KaiTi", "STKaiti", serif;
    font-size: clamp(2rem, 5vw, 3.4rem);
    font-weight: 500;
}

.vue-role-badge {
    padding: 8px 14px;
    border: 1px solid rgba(211, 47, 47, 0.25);
    border-radius: 999px;
    color: #a11218;
    background: rgba(255, 255, 255, 0.72);
}

.vue-header-actions {
    display: flex;
    align-items: center;
    gap: 10px;
}

.vue-elder-toggle {
    min-height: 40px;
    padding: 0 14px;
    border: 1px solid rgba(211, 47, 47, 0.22);
    border-radius: 999px;
    color: #8e0000;
    background: rgba(255, 255, 255, 0.72);
    font-weight: 700;
    cursor: pointer;
}

.vue-elder-toggle.is-active {
    color: #fff8df;
    background: linear-gradient(135deg, #c62828, #8e0000);
}

.vue-dashboard.is-elder-mode .vue-dashboard-main {
    font-size: 18px;
}

.module-page-enter-active,
.module-page-leave-active {
    transition:
        opacity 150ms ease,
        transform 150ms ease;
}

.module-page-enter-from {
    opacity: 0;
    transform: translateY(6px);
}

.module-page-leave-to {
    opacity: 0;
    transform: translateY(-4px);
}

@media (max-width: 860px) {
    .vue-dashboard {
        display: block;
        min-height: 100vh;
    }

    .vue-sidebar {
        position: fixed;
        inset: 0 auto 0 0;
        z-index: 120;
        width: min(86vw, 320px);
        height: 100dvh;
        padding: 22px 18px 28px;
        overflow-y: auto;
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

    .vue-mobile-menu-toggle {
        position: fixed;
        top: 15px;
        left: 15px;
        z-index: 110;
        display: flex;
        align-items: center;
        gap: 7px;
        min-height: 42px;
        padding: 0 13px;
        border: 1px solid rgba(255, 255, 255, 0.24);
        border-radius: 13px;
        color: #fff8df;
        background: rgba(54, 13, 18, 0.82);
        box-shadow: 0 8px 22px rgba(24, 5, 10, 0.18);
        backdrop-filter: blur(10px);
        cursor: pointer;
    }

    .is-bride-bg .vue-mobile-menu-toggle {
        color: #69253b;
        border-color: rgba(146, 48, 78, 0.2);
        background: rgba(255, 248, 251, 0.86);
    }

    .vue-mobile-menu-toggle svg {
        width: 21px;
        height: 21px;
    }

    .vue-mobile-overlay {
        position: fixed;
        inset: 0;
        z-index: 115;
        display: block;
        border: 0;
        opacity: 0;
        pointer-events: none;
        background: rgba(25, 7, 12, 0.52);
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
        width: 38px;
        height: 38px;
        place-items: center;
        border: 1px solid rgba(255, 255, 255, 0.22);
        border-radius: 50%;
        color: inherit;
        background: rgba(255, 255, 255, 0.1);
        font-size: 24px;
        cursor: pointer;
    }

    .vue-brand {
        padding-right: 42px;
    }

    .vue-nav {
        grid-template-columns: 1fr;
        gap: 8px;
    }

    .vue-logout {
        margin-top: auto;
    }

    .vue-dashboard-main {
        padding: 78px 16px 18px;
    }

    .vue-dashboard-header {
        display: grid;
        gap: 14px;
    }

    .vue-header-actions {
        flex-wrap: wrap;
    }

    :global(body.mobile-nav-open) {
        overflow: hidden;
    }
}
</style>
