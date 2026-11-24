<script setup lang="ts">
import { onBeforeUnmount, watchEffect } from 'vue';
import { RouterView, useRoute } from 'vue-router';

const route = useRoute();

watchEffect(() => {
    document.body.className = route.meta.bodyClass || '';
    document.title = route.meta.title || '囍事帮';
});

onBeforeUnmount(() => {
    document.body.className = '';
});
</script>

<template>
    <RouterView v-slot="{ Component }">
        <Transition name="route-page" mode="out-in">
            <component :is="Component" />
        </Transition>
    </RouterView>
</template>
