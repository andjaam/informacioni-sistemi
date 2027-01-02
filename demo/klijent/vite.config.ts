import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Gotova aplikacija ide u server, pa se sve pokreće jednim jar fajlom.
// Pri razvoju (npm run dev) pozivi ka /api se prosleđuju serveru.
export default defineConfig({
  plugins: [react()],
  build: { outDir: '../server/src/main/resources/static', emptyOutDir: true },
  server: { proxy: { '/api': 'http://localhost:8080' } },
})
