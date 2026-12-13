import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

const backend = 'http://127.0.0.1:8080'
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173, strictPort: true,
    watch: { ignored: ['**/tmp/**', '**/.npm/**'] },
    fs: { deny: ['.env', '.env.*', '*.{crt,pem}', '**/.git/**', '**/tmp/**', '**/.npm/**'] },
    proxy: { '/api': backend, '/uploads': backend },
  },
})
