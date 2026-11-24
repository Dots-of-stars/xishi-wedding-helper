import { createApp } from 'vue';
import { createPinia } from 'pinia';
import App from './App.vue';
import { router } from './router';
import { useAuthStore } from './stores/auth';
import { configureAuthAdapter } from './api/client';
import './style.css';
import './styles/vue-app.css';

const app = createApp(App);
const pinia = createPinia();
app.use(pinia);

const auth = useAuthStore(pinia);
configureAuthAdapter({
    getAccessToken: () => auth.accessToken,
    refresh: async () => {
        const restored = await auth.refresh();
        return restored ? auth.accessToken : null;
    },
    onUnauthorized: () => {
        auth.clear();
        if (router.currentRoute.value.meta.requiresAuth) {
            void router.replace({
                name: 'select-role',
                query: {
                    redirect: router.currentRoute.value.fullPath,
                    reason: 'expired'
                }
            });
        }
    }
});

app.use(router);
app.mount('#app');
