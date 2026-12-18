import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // Listen on all interfaces so the dev server is reachable through the Docker port mapping.
    host: '0.0.0.0',
    port: 5173,
    strictPort: true,
    // The API is reached through the dev server, so the browser sees a single origin
    // (session and CSRF cookies just work, no CORS). In Docker the target is the backend service.
    proxy: {
      '/api': process.env.API_PROXY_TARGET ?? 'http://localhost:8080',
    },
  },
})
