import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // 로그인 기능이 없으므로 내 컴퓨터에서만 접속할 수 있게 한다.
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    // /api 요청을 Spring Boot로 전달한다. 브라우저에서는 같은 출처라 CORS 설정이 필요 없다.
    proxy: {
      '/api': 'http://127.0.0.1:8080',
    },
  },
})
