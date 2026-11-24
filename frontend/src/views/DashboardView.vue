<script setup lang="ts">
import { computed, ref } from 'vue';
import { RouterLink, RouterView, useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';

interface MenuItem {
    path: string;
    label: string;
    description: string;
    mark: string;
}

const router = useRouter();
const auth = useAuthStore();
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
    const gifts: MenuItem = {
        path: '/dashboard/gifts',
        label: '礼金账本',
        description: '父母专属礼金记录',
        mark: '礼'
    };

    if (auth.role === 'SIBLING') {
        return [tasks];
    }
    if (auth.role === 'FATHER' || auth.role === 'MOTHER') {
        return [tasks, games, gifts];
    }
    if (auth.role === 'HOST') {
        return [tasks, games];
    }
    return [tasks, games];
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
                <RouterLink
                    v-for="item in menuItems"
                    :key="item.path"
                    :to="item.path">
                    <span class="vue-nav-mark">{{ item.mark }}</span>
                    <span>
                        <strong>{{ item.label }}</strong>
                        <small>{{ item.description }}</small>
                    </span>
                </RouterLink>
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

            <RouterView v-slot="{ Component }">
                <Transition name="module-page" mode="out-in">
                    <component :is="Component" />
                </Transition>
            </RouterView>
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
        grid-template-columns: 1fr;
    }

    .vue-sidebar {
        position: static;
        height: auto;
        padding: 18px;
    }

    .vue-nav {
        grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
    }

    .vue-logout {
        margin-top: 0;
    }
}
</style>
