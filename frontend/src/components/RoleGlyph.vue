<script setup lang="ts">
defineProps<{
    role: string;
}>();
</script>

<template>
    <svg
        v-if="role === 'GROOM'"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <path d="M7 4.5 12 9l5-4.5" />
        <path d="M5.5 6.2 9.8 10 7.2 14.2 4 11.4Z" />
        <path d="m18.5 6.2-4.3 3.8 2.6 4.2 3.2-2.8Z" />
        <path d="M9.8 10.2 12 11.8l2.2-1.6" />
        <path d="M12 11.8V20" />
        <path d="m10.2 17 1.8 3 1.8-3" />
        <circle cx="12" cy="3.2" r="1.2" />
    </svg>
    <svg
        v-else-if="role === 'BRIDE'"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <path d="M5 8.5Q12 2.7 19 8.5" />
        <path d="M4 9h16" />
        <path d="M7 9v2.2M12 7.5v3.7M17 9v2.2" />
        <path d="M6.5 14.2Q12 10.4 17.5 14.2" />
        <path d="M8.3 14.2v5.1M15.7 14.2v5.1" />
        <circle cx="12" cy="13.1" r="1.8" />
        <path d="m12 15 1.6 4.5M12 15l-1.6 4.5" />
    </svg>
    <svg
        v-else-if="role === 'FATHER'"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <rect x="4" y="3" width="16" height="18" rx="2.6" />
        <path d="M7.4 6.2h9.2M7.4 17.8h9.2" />
        <circle cx="12" cy="12" r="4.2" />
        <path d="M9.9 9.6h4.2M9.9 14.4h4.2M9.9 9.6v4.8M14.1 9.6v4.8" />
    </svg>
    <svg
        v-else-if="role === 'MOTHER'"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <path d="M12 8.3c-4.9-4-8.2 3.7-3.7 8.1 2.1 2 5.6 2.9 8.3.8 4.6-3.6 3.3-9.6.4-9.7-1.8 0-3.4.6-5 .8Z" />
        <path d="M12 8.3Q13.2 4.6 16.7 3q.2 3.3-2.8 5.1" />
        <path d="M12 8.5Q9.8 5.8 7.2 5.8" />
    </svg>
    <svg
        v-else-if="role === 'SIBLING'"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <rect x="4.2" y="3.2" width="15.6" height="17.6" rx="2.2" />
        <path d="M4.2 7.4Q12 12.7 19.8 7.4" />
        <circle cx="12" cy="12.4" r="3.1" />
        <path d="M10.3 12.4h3.4M12 10.7v3.4" />
        <path d="M8.5 17.3h7" />
    </svg>
    <svg
        v-else-if="role === 'HOST'"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <path d="M6 3.5h9l3 3v14H6Z" />
        <path d="M15 3.5v3h3" />
        <path d="M8.5 9h5.5M8.5 12h7M8.5 15h4.2" />
        <circle cx="15.4" cy="17" r="2.2" />
        <path d="M13.8 19.1h3.2" />
    </svg>
    <svg
        v-else
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        stroke-linecap="round"
        stroke-linejoin="round">
        <circle cx="9" cy="8" r="3" />
        <circle cx="17" cy="9" r="2.4" />
        <path d="M3.8 18.5Q4.5 13.7 9 13.7t5.2 4.8" />
        <path d="M14.2 14.3q3.8-.7 5.8 3.4" />
        <path d="M12 3.5v2M11 4.5h2" />
    </svg>
</template>
