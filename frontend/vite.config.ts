import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { loadEnv } from 'vite'
import { defineConfig } from 'vitest/config'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // Read the ROOT .env (one level up) so backend and frontend share one config file.
  // The '' prefix means "load all variables", not only VITE_-prefixed ones;
  // that is safe here because this code runs in Node (the dev server), not in the browser.
  const env = loadEnv(mode, '..', '')
  const backendPort = env.BACKEND_PORT || '8080'

  return {
    plugins: [react(), tailwindcss()],
    // Only VITE_-prefixed variables from the root .env are exposed to browser code.
    envDir: '..',
    // Vitest: unit tests run in a simulated browser (jsdom), no real browser needed.
    test: { environment: 'jsdom', setupFiles: './src/test-setup.ts' },
    server: {
      port: 5173,
      // DEV PROXY: the browser talks to http://localhost:5173/api/... and Vite forwards it
      // to Spring Boot. The browser only ever sees ONE origin, so no CORS problems in dev.
      proxy: {
        '/api': {
          target: `http://localhost:${backendPort}`,
          changeOrigin: true,
        },
        // The order chat WebSocket. `ws: true` makes the proxy forward the upgrade handshake too.
        '/ws': {
          target: `http://localhost:${backendPort}`,
          ws: true,
        },
      },
    },
  }
})
