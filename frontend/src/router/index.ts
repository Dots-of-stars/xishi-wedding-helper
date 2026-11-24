import { createRouter, createWebHistory } from 'vue-router';
import { useAuthStore } from '../stores/auth';

export const router = createRouter({
    history: createWebHistory(),
    routes: [
        {
            path: '/',
            name: 'welcome',
            component: () => import('../views/WelcomeView.vue'),
            meta: {
                title: '囍事帮 · 新春欢乐',
                bodyClass: 'welcome-body'
            }
        },
        {
            path: '/select-role',
            name: 'select-role',
            component: () => import('../views/LoginView.vue'),
            meta: {
                title: '囍事帮 · 选择身份',
                bodyClass: 'home-body'
            }
        },
        {
            path: '/dashboard',
            name: 'dashboard',
            component: () => import('../views/DashboardView.vue'),
            meta: {
                title: '囍事帮 · 家庭工作台',
                bodyClass: 'dashboard-body',
                requiresAuth: true
            }
        },
        {
            path: '/chat',
            redirect: '/dashboard'
        },
        {
            path: '/:pathMatch(.*)*',
            redirect: '/'
        }
    ],
    scrollBehavior() {
        return { top: 0 };
    }
});

router.beforeEach(async (to) => {
    if (to.path !== '/' && to.path.endsWith('/')) {
        return {
            path: to.path.replace(/\/+$/, ''),
            query: to.query,
            hash: to.hash,
            replace: true
        };
    }
    if (!to.meta.requiresAuth) {
        return true;
    }
    const auth = useAuthStore();
    const restored = await auth.ensureSession();
    if (restored) {
        return true;
    }
    return {
        name: 'select-role',
        query: {
            redirect: to.fullPath,
            reason: 'expired'
        }
    };
});
