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
            component: () => import('../views/DashboardView.vue'),
            meta: {
                title: '囍事帮 · 家庭工作台',
                bodyClass: 'dashboard-body',
                requiresAuth: true
            },
            children: [
                {
                    path: '',
                    redirect: '/dashboard/home'
                },
                {
                    path: 'home',
                    name: 'home',
                    component: () => import('../components/dashboard/HomeDashboard.vue'),
                    meta: {
                        title: '囍事帮 · 今日筹备'
                    }
                },
                {
                    path: 'tasks',
                    name: 'tasks',
                    component: () => import('../components/tasks/TaskPage.vue'),
                    meta: {
                        title: '任务管理 · 囍事帮'
                    }
                },
                {
                    path: 'activity',
                    name: 'activity',
                    component: () => import('../components/activity/FamilyTimeline.vue'),
                    meta: {
                        title: '家庭动态 · 囍事帮'
                    }
                },
                {
                    path: 'gifts',
                    name: 'gifts',
                    component: () => import('../components/gifts/GiftLedger.vue'),
                    meta: {
                        title: '礼金账本 · 囍事帮',
                        allowedRoles: ['FATHER', 'MOTHER']
                    }
                },
                {
                    path: 'games',
                    name: 'games',
                    component: () => import('../components/games/GameCenter.vue'),
                    meta: {
                        title: '游戏中心 · 囍事帮',
                        allowedRoles: ['GROOM', 'BRIDE', 'FATHER', 'MOTHER', 'HOST', 'OTHER']
                    }
                },
                {
                    path: 'feedback',
                    name: 'feedback',
                    component: () => import('../components/feedback/FeedbackReview.vue'),
                    meta: {
                        title: '用户反馈 · 囍事帮',
                        allowedRoles: ['HOST']
                    }
                }
            ]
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
        if (
            to.meta.allowedRoles
            && !to.meta.allowedRoles.includes(auth.role)
        ) {
            return { name: 'tasks' };
        }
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
