import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

export default defineConfig({
    plugins: [vue()],
    server: {
        host: '0.0.0.0',
        port: Number(process.env.FRONTEND_PORT || 5173),
        strictPort: true,
        proxy: {
            '/api': {
                target: process.env.VITE_API_PROXY_TARGET || 'http://localhost:8080',
                changeOrigin: true
            }
        }
    },
    preview: {
        host: '0.0.0.0',
        port: Number(process.env.FRONTEND_PREVIEW_PORT || 4173)
    },
    build: {
        outDir: 'dist',
        emptyOutDir: true
    }
});
