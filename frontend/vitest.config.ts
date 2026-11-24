import { defineConfig } from 'vitest/config';
import vue from '@vitejs/plugin-vue';

export default defineConfig({
    plugins: [vue()],
    test: {
        environment: 'jsdom',
        globals: true,
        setupFiles: ['./src/tests/setup.ts'],
        include: ['src/**/*.test.ts'],
        coverage: {
            provider: 'v8',
            reporter: ['text', 'json-summary'],
            include: [
                'src/api/**/*.ts',
                'src/stores/**/*.ts',
                'src/composables/**/*.ts',
                'src/utils/**/*.ts'
            ],
            exclude: [
                'src/tests/**'
            ]
        }
    }
});
