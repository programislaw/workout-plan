import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Proxy do backendu Spring Boot, dzięki temu nie potrzeba CORS.
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy: { '/api': 'http://localhost:8081' } },
})
