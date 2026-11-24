<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
import { request } from '../api/client';

interface MenuItem {
    id: 'tasks' | 'games' | 'gifts';
    label: string;
    description: string;
    mark: string;
}

const router = useRouter();
const auth = useAuthStore();
const activeSection = ref<MenuItem['id']>('tasks');
const taskCount = ref<number | null>(null);
const taskCountError = ref('');
const loggingOut = ref(false);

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
        id: 'tasks',
        label: '任务管理',
        description: '查看并推进婚礼筹备任务',
        mark: '任'
    };
    const games: MenuItem = {
        id: 'games',
        label: '游戏中心',
        description: '挑选接亲与晚宴互动游戏',
        mark: '乐'
    };
    const gifts: MenuItem = {
        id: 'gifts',
        label: '礼金账本',
        description: '专属父母角色的礼金记录',
        mark: '礼'
    };

    if (auth.role === 'SIBLING') {
        return [tasks];
    }
    if (auth.role === 'FATHER' || auth.role === 'MOTHER') {
        return [tasks, gifts];
    }
    if (auth.role === 'HOST') {
        return [tasks, games, gifts];
    }
    return [tasks, games];
});

const currentMenu = computed(() => (
    menuItems.value.find((item) => item.id === activeSection.value) || menuItems.value[0]
));

async function loadTaskCount(): Promise<void> {
    taskCountError.value = '';
    try {
        const result = await request<{ count: number }>('/api/tasks/count');
        taskCount.value = result.count;
    } catch (error) {
        taskCountError.value = error instanceof Error
            ? error.message
            : '任务数量读取失败';
    }
}

async function logout(): Promise<void> {
    loggingOut.value = true;
    await auth.logout();
    await router.replace('/select-role');
}

onMounted(loadTaskCount);
</script>

<template>
    <div class="vue-dashboard">
        <aside class="vue-sidebar">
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
                <button
                    v-for="item in menuItems"
                    :key="item.id"
                    type="button"
                    :class="{ 'is-active': activeSection === item.id }"
                    @click="activeSection = item.id">
                    <span class="vue-nav-mark">{{ item.mark }}</span>
                    <span>
                        <strong>{{ item.label }}</strong>
                        <small>{{ item.description }}</small>
                    </span>
                </button>
            </nav>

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
                <span class="vue-role-badge">{{ roleLabel }}</span>
            </header>

            <section v-if="activeSection === 'tasks'" class="vue-content-grid">
                <article class="vue-hero-card">
                    <span class="vue-card-kicker">TASK OVERVIEW</span>
                    <h2>今天的喜事，正在有序发生</h2>
                    <p>Vue 单入口和登录续签已经接入。任务卡片、筛选和乐观更新将在下一阶段完成组件化迁移。</p>
                    <div class="vue-stat-row">
                        <div>
                            <strong>{{ taskCount ?? '—' }}</strong>
                            <span>当前任务</span>
                        </div>
                        <div>
                            <strong>{{ auth.profile?.memberId ?? '—' }}</strong>
                            <span>成员编号</span>
                        </div>
                    </div>
                    <p v-if="taskCountError" class="vue-error">{{ taskCountError }}</p>
                </article>

                <article class="vue-info-card">
                    <span class="vue-card-kicker">MIGRATION CHECKPOINT</span>
                    <h2>认证链路已切换</h2>
                    <ul>
                        <li>Access Token 只保存在 Pinia 内存</li>
                        <li>刷新页面通过 HttpOnly Cookie 恢复身份</li>
                        <li>401 时共享刷新请求并自动重试一次</li>
                        <li>前端角色只用于显示，不参与接口授权</li>
                    </ul>
                </article>
            </section>

            <section v-else class="vue-placeholder">
                <span class="vue-placeholder-mark">{{ currentMenu.mark }}</span>
                <p>MODULE IN PROGRESS</p>
                <h2>{{ currentMenu.label }}</h2>
                <span>{{ currentMenu.description }}</span>
                <small>当前阶段先完成统一 Router 与认证基础，业务页面将在后续阶段迁移。</small>
            </section>
        </main>
    </div>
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

.vue-nav button {
    display: flex;
    align-items: center;
    gap: 12px;
    width: 100%;
    padding: 14px;
    border: 1px solid transparent;
    border-radius: 16px;
    color: rgba(255, 247, 221, 0.78);
    text-align: left;
    background: transparent;
    cursor: pointer;
    transition: 160ms ease;
}

.vue-nav button:hover,
.vue-nav button.is-active {
    color: #fff7dd;
    border-color: rgba(255, 222, 130, 0.26);
    background: rgba(255, 255, 255, 0.1);
    transform: translateX(3px);
}

.vue-nav-mark {
    width: 34px;
    height: 34px;
    flex: 0 0 auto;
    display: grid;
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
    margin-top: auto;
    min-height: 46px;
    border: 1px solid rgba(255, 222, 130, 0.32);
    border-radius: 14px;
    color: #ffe59a;
    background: rgba(0, 0, 0, 0.12);
    cursor: pointer;
}

.vue-dashboard-main {
    padding: clamp(24px, 4vw, 54px);
}

.vue-dashboard-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 20px;
    margin-bottom: 32px;
}

.vue-dashboard-header p,
.vue-card-kicker,
.vue-placeholder > p {
    margin: 0 0 8px;
    color: #a5683f;
    font-size: 11px;
    letter-spacing: 0.18em;
}

.vue-dashboard-header h1 {
    margin: 0;
    font-family: "KaiTi", "STKaiti", serif;
    font-size: clamp(2rem, 5vw, 3.5rem);
    font-weight: 500;
}

.vue-role-badge {
    padding: 8px 14px;
    border: 1px solid rgba(211, 47, 47, 0.25);
    border-radius: 999px;
    color: #a11218;
    background: rgba(255, 255, 255, 0.72);
}

.vue-content-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.5fr) minmax(280px, 0.8fr);
    gap: 22px;
}

.vue-hero-card,
.vue-info-card,
.vue-placeholder {
    border: 1px solid rgba(139, 92, 52, 0.12);
    border-radius: 24px;
    background: rgba(255, 255, 255, 0.86);
    box-shadow: 0 18px 45px rgba(93, 46, 22, 0.08);
}

.vue-hero-card {
    padding: clamp(24px, 5vw, 46px);
}

.vue-hero-card h2,
.vue-info-card h2,
.vue-placeholder h2 {
    margin: 0 0 14px;
    font-family: "KaiTi", "STKaiti", serif;
    font-size: clamp(1.7rem, 4vw, 2.6rem);
    font-weight: 500;
}

.vue-hero-card > p,
.vue-info-card li {
    color: #72504a;
    line-height: 1.8;
}

.vue-stat-row {
    display: flex;
    gap: 16px;
    margin-top: 28px;
}

.vue-stat-row div {
    min-width: 120px;
    padding: 16px 20px;
    border-radius: 18px;
    background: #f8eee8;
}

.vue-stat-row strong,
.vue-stat-row span {
    display: block;
}

.vue-stat-row strong {
    color: #b51f27;
    font-size: 28px;
}

.vue-stat-row span {
    color: #7b5b54;
    font-size: 12px;
}

.vue-info-card {
    padding: 28px;
}

.vue-info-card ul {
    margin: 0;
    padding-left: 20px;
}

.vue-error {
    color: #b51f27;
}

.vue-placeholder {
    min-height: 55vh;
    display: grid;
    place-items: center;
    align-content: center;
    gap: 12px;
    padding: 40px;
    text-align: center;
}

.vue-placeholder-mark {
    width: 80px;
    height: 80px;
    display: grid;
    place-items: center;
    border-radius: 26px;
    color: #7d0911;
    background: linear-gradient(145deg, #fff0b6, #d9a53d);
    font-family: "KaiTi", "STKaiti", serif;
    font-size: 36px;
}

.vue-placeholder small {
    max-width: 420px;
    color: #8c6960;
    line-height: 1.7;
}

@media (max-width: 860px) {
    .vue-dashboard {
        grid-template-columns: 1fr;
    }

    .vue-sidebar {
        position: static;
        height: auto;
        padding: 18px;
    }

    .vue-nav {
        grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
    }

    .vue-logout {
        margin-top: 0;
    }

    .vue-content-grid {
        grid-template-columns: 1fr;
    }
}
</style>
