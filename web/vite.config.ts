import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // Open the app through the gateway, not on this port: that is where login and the API live.
  // Live reload connects straight to Vite.
  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    hmr: { host: '127.0.0.1', clientPort: 5173 },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test-setup.ts',
    coverage: {
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/**/*.stories.tsx', 'src/**/*.d.ts', 'src/test-*', 'src/fixtures.ts', 'src/main.tsx'],
      reporter: ['text', 'html'],
    },
  },
})
