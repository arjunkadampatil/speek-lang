import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const proxy = { '/api': { target: env.API_PROXY_TARGET || 'http://localhost:8080', changeOrigin: true } };
  return {
    plugins: [react(), tailwindcss()],
    server: { proxy, fs: { allow: ['..'] } },
    preview: { proxy },
    test: {
      environment: 'jsdom',
      setupFiles: './src/test-setup.js',
      include: ['src/**/*.test.{js,jsx}'],
    },
  };
});
