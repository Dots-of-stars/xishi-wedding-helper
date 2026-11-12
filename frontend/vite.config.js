import { fileURLToPath, URL } from 'node:url';
import { defineConfig } from 'vite';

const rootDirectory = fileURLToPath(new URL('.', import.meta.url));

export default defineConfig({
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
        emptyOutDir: true,
        rollupOptions: {
            input: {
                welcome: `${rootDirectory}index.html`,
                selectRole: `${rootDirectory}select-role/index.html`,
                dashboard: `${rootDirectory}dashboard/index.html`
            }
        }
    }
});
