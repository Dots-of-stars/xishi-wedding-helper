<script setup lang="ts">
import { onBeforeUnmount, watchEffect } from 'vue';
import { RouterView, useRoute } from 'vue-router';
import { useUiStore } from './stores/ui';

const route = useRoute();
const ui = useUiStore();

watchEffect(() => {
    document.body.classList.remove(
        'welcome-body',
        'home-body',
        'dashboard-body'
    );
    if (route.meta.bodyClass) {
        document.body.classList.add(route.meta.bodyClass);
    }
    document.body.classList.toggle('elder-mode', ui.elderMode);
    document.documentElement.classList.toggle('elder-mode', ui.elderMode);
    document.title = route.meta.title || '囍事帮';
});

onBeforeUnmount(() => {
    document.body.className = '';
    document.documentElement.classList.remove('elder-mode');
});
</script>

<template>
    <RouterView v-slot="{ Component }">
        <Transition name="route-page" mode="out-in">
            <component :is="Component" />
        </Transition>
    </RouterView>
</template>
